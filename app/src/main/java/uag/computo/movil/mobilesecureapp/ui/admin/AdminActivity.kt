package uag.computo.movil.mobilesecureapp.ui.admin

import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.recyclerview.widget.LinearLayoutManager
import kotlinx.coroutines.launch
import uag.computo.movil.mobilesecureapp.databinding.ActivityAdminBinding
import uag.computo.movil.mobilesecureapp.utils.RoleUtils
import uag.computo.movil.mobilesecureapp.data.model.UserRole
import uag.computo.movil.mobilesecureapp.data.model.UserManagement

class AdminActivity : AppCompatActivity() {

    private lateinit var binding: ActivityAdminBinding
    private val viewModel: AdminViewModel by viewModels()
    private lateinit var userAdapter: UserManagementAdapter
    private lateinit var auditAdapter: AuditAdapter // NUEVO: adaptador de auditoría

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Verificación de rol ADMIN
        if (!RoleUtils.getCurrentUserRoleSync().equals(UserRole.ADMIN)) {
            Toast.makeText(
                this,
                "⛔ Acceso denegado. Se requiere rol de administrador.",
                Toast.LENGTH_LONG
            ).show()
            finish()
            return
        }

        binding = ActivityAdminBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupToolbar()
        setupRecyclerViews() // MODIFICADO: configura ambos RecyclerViews
        setupListeners()
        observeUiState()

        // Cargar datos
        viewModel.loadStatistics()
        viewModel.loadUsersFromFirestore()
        viewModel.loadAuditEvents()
    }

    private fun setupToolbar() {
        setSupportActionBar(binding.toolbar)
        supportActionBar?.apply {
            title = "Panel de Administración"
            setDisplayHomeAsUpEnabled(true)
        }
        binding.toolbar.setNavigationOnClickListener {
            finish()
        }
    }

    // MODIFICADO: Configura ambos RecyclerViews
    private fun setupRecyclerViews() {
        // 1. Usuarios
        userAdapter = UserManagementAdapter(
            onRoleChange = { user, newRole ->
                showChangeRoleDialog(user, newRole)
            },
            onDeleteUser = { user ->
                showDeleteUserDialog(user)
            }
        )

        binding.rvUsers.layoutManager = LinearLayoutManager(this)
        binding.rvUsers.adapter = userAdapter

        // 2. Auditoría
        auditAdapter = AuditAdapter()
        binding.rvAudit.layoutManager = LinearLayoutManager(this)
        binding.rvAudit.adapter = auditAdapter
    }

    private fun setupListeners() {
        binding.btnRefresh.setOnClickListener {
            viewModel.loadStatistics()
            viewModel.loadUsersFromFirestore()
            viewModel.loadAuditEvents()
            Toast.makeText(this, "🔄 Actualizando datos...", Toast.LENGTH_SHORT).show()
        }
    }

    private fun showChangeRoleDialog(user: UserManagement, newRole: String) {
        AlertDialog.Builder(this)
            .setTitle("Cambiar rol")
            .setMessage("¿Deseas cambiar el rol de ${user.email} a $newRole?")
            .setPositiveButton("Aceptar") { _, _ ->
                viewModel.updateUserRole(user.uid, user.email, newRole)
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun showDeleteUserDialog(user: UserManagement) {
        AlertDialog.Builder(this)
            .setTitle("Eliminar usuario")
            .setMessage("¿Deseas eliminar al usuario ${user.email}?\n\nEsta acción no se puede deshacer.")
            .setPositiveButton("Eliminar") { _, _ ->
                viewModel.deleteUser(user.uid, user.email)
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    // MODIFICADO: Observa el estado incluyendo auditEvents
    private fun observeUiState() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state ->
                    // Estadísticas
                    binding.tvTotalEvidences.text = state.totalEvidences.toString()
                    binding.tvTotalUsers.text = state.totalUsers.toString()
                    binding.tvSyncedEvidences.text = state.syncedEvidences.toString()

                    val currentUserEmail = com.google.firebase.auth.FirebaseAuth.getInstance()
                        .currentUser?.email ?: "Administrador"
                    binding.tvAdminEmail.text = "👤 $currentUserEmail"

                    // Lista de usuarios
                    if (::userAdapter.isInitialized) {
                        userAdapter.submitList(state.users)
                    }

                    // Lista de auditoría - NUEVO
                    if (::auditAdapter.isInitialized) {
                        auditAdapter.submitList(state.auditEvents)
                    }

                    // Mostrar u ocultar empty state para auditoría
                    if (state.auditEvents.isEmpty()) {
                        binding.tvAuditEmpty.visibility = View.VISIBLE
                        binding.rvAudit.visibility = View.GONE
                    } else {
                        binding.tvAuditEmpty.visibility = View.GONE
                        binding.rvAudit.visibility = View.VISIBLE
                    }

                    // Estado de carga
                    binding.progressBar.visibility = if (state.isLoading) View.VISIBLE else View.GONE

                    // Mensajes
                    state.apiMessage?.let {
                        Toast.makeText(
                            this@AdminActivity,
                            it,
                            Toast.LENGTH_LONG
                        ).show()
                        viewModel.clearApiMessage()
                    }

                    state.errorMessage?.let {
                        Toast.makeText(
                            this@AdminActivity,
                            "❌ $it",
                            Toast.LENGTH_LONG
                        ).show()
                        viewModel.clearError()
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.loadStatistics()
        viewModel.loadUsersFromFirestore()
        viewModel.loadAuditEvents()
    }
}