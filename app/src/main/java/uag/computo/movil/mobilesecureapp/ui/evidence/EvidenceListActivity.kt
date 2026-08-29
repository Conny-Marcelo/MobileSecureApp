package uag.computo.movil.mobilesecureapp.ui.evidence

import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.View
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import uag.computo.movil.mobilesecureapp.R
import uag.computo.movil.mobilesecureapp.data.model.Evidence
import uag.computo.movil.mobilesecureapp.data.model.Severity
import uag.computo.movil.mobilesecureapp.data.repository.AuditRepository
import uag.computo.movil.mobilesecureapp.databinding.ActivityEvidenceListBinding
import uag.computo.movil.mobilesecureapp.utils.PermissionUtils
import uag.computo.movil.mobilesecureapp.utils.RoleUtils

class EvidenceListActivity : AppCompatActivity() {

    private lateinit var binding: ActivityEvidenceListBinding
    private val viewModel: EvidenceViewModel by viewModels {
        EvidenceViewModelFactory(application)
    }
    private lateinit var adapter: EvidenceListAdapter
    private var isAdmin = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityEvidenceListBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupToolbar()
        setupListeners()

        lifecycleScope.launch {
            isAdmin = RoleUtils.isCurrentUserAdmin()
            setupRecyclerView()
            supportActionBar?.title = if (isAdmin) {
                "Todas las evidencias"
            } else {
                "Mis evidencias"
            }

            // Mostrar splash de carga
            showLoadingSplash()

            // Cargar evidencias después de un breve delay
            delay(300)
            viewModel.loadEvidences()
        }

        observeUiState()
    }

    private fun showLoadingSplash() {
        // Mostrar progress y ocultar contenido
        binding.progressBar.visibility = View.VISIBLE
        binding.rvEvidences.visibility = View.GONE
        binding.emptyState.visibility = View.GONE
    }

    private fun hideLoadingSplash() {
        binding.progressBar.visibility = View.GONE
    }

    private fun setupToolbar() {
        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        binding.toolbar.setNavigationOnClickListener { finish() }
    }

    private fun setupRecyclerView() {
        adapter = EvidenceListAdapter(
            onItemClick = { evidence ->
                logEvent("EVIDENCE_VIEWED", "Visualización de evidencia ${evidence.id}")
                showEvidenceDetail(evidence)
            },
            onItemDelete = { evidence ->
                showDeleteConfirmation(evidence)
            },
            isAdminMode = isAdmin
        )
        binding.rvEvidences.adapter = adapter
    }

    private fun setupListeners() {
        binding.fabCapture.setOnClickListener {
            if (isAdmin) {
                Toast.makeText(
                    this,
                    "Los administradores consultan metadatos. Las evidencias se capturan desde cuentas de usuario.",
                    Toast.LENGTH_LONG
                ).show()
                return@setOnClickListener
            }
            openCaptureModule()
        }

        binding.swipeRefresh.setOnRefreshListener {
            viewModel.loadEvidences()
        }
    }

    private fun openCaptureModule() {
        if (PermissionUtils.hasCameraPermissions(this)) {
            logEvent("PHOTO_CAPTURED", "Usuario inició una nueva captura.")
            startActivity(Intent(this, CaptureEvidenceActivity::class.java))
        } else {
            PermissionUtils.requestCameraPermissions(this, CAMERA_PERMISSION_REQUEST)
        }
    }

    private fun observeUiState() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state ->
                    binding.swipeRefresh.isRefreshing = false

                    // Ocultar splash de carga cuando se carguen los datos
                    if (!state.isLoading) {
                        hideLoadingSplash()
                    }

                    if (::adapter.isInitialized) {
                        adapter.submitList(state.evidences)
                    }

                    // Empty state
                    if (state.evidences.isEmpty() && !state.isLoading) {
                        binding.emptyState.visibility = View.VISIBLE
                        binding.rvEvidences.visibility = View.GONE
                        binding.tvEmpty.text = if (isAdmin) {
                            "No hay evidencias registradas."
                        } else {
                            "No tienes evidencias.\n\nCaptura tu primera evidencia con el botón +."
                        }
                    } else if (!state.isLoading) {
                        binding.emptyState.visibility = View.GONE
                        binding.rvEvidences.visibility = View.VISIBLE
                    }

                    state.apiSyncStatus?.let {
                        Toast.makeText(this@EvidenceListActivity, it, Toast.LENGTH_LONG).show()
                        viewModel.clearSaveState()
                    }

                    state.errorMessage?.let {
                        Toast.makeText(this@EvidenceListActivity, "❌ $it", Toast.LENGTH_LONG).show()
                        viewModel.clearSaveState()
                    }

                    if (state.isDeleted) {
                        Toast.makeText(
                            this@EvidenceListActivity,
                            "🗑️ Evidencia eliminada correctamente",
                            Toast.LENGTH_SHORT
                        ).show()
                        viewModel.clearDeleteState()
                        viewModel.loadEvidences()
                    }

                    if (state.isImageSaved) {
                        viewModel.clearSaveState()
                    }
                }
            }
        }
    }

    private fun showEvidenceDetail(evidence: Evidence) {
        val intent = Intent(this, EvidenceDetailActivity::class.java)
        intent.putExtra(EvidenceDetailActivity.EXTRA_EVIDENCE_ID, evidence.id)
        startActivity(intent)
    }

    private fun showDeleteConfirmation(evidence: Evidence) {
        AlertDialog.Builder(this)
            .setTitle("Eliminar evidencia")
            .setMessage(
                if (isAdmin) {
                    "Se eliminarán los metadatos de esta evidencia. La imagen local del usuario no será modificada."
                } else {
                    "¿Deseas eliminar esta evidencia? Esta acción no se puede deshacer."
                }
            )
            .setPositiveButton("Eliminar") { _, _ ->
                logEvent("EVIDENCE_DELETED", "Solicitud de eliminación: ${evidence.id}")
                viewModel.deleteEvidence(evidence.id)
            }
            .setNegativeButton("Cancelar", null)
            .show()
    }

    private fun logEvent(eventType: String, description: String) {
        lifecycleScope.launch {
            AuditRepository().logEvent(
                eventType = eventType,
                description = description,
                severity = Severity.INFO
            )
        }
    }

    override fun onResume() {
        super.onResume()
        if (::adapter.isInitialized) {
            viewModel.loadEvidences()
        }
    }

    companion object {
        private const val CAMERA_PERMISSION_REQUEST = 100
    }
}