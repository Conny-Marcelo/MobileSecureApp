package uag.computo.movil.mobilesecureapp.ui.evidence

import android.Manifest
import android.content.Intent
import android.location.Location
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.FileProvider
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.google.android.gms.location.LocationServices
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import uag.computo.movil.mobilesecureapp.R
import uag.computo.movil.mobilesecureapp.data.model.ExifMetadata
import uag.computo.movil.mobilesecureapp.data.model.SensorData
import uag.computo.movil.mobilesecureapp.databinding.ActivityCaptureEvidenceBinding
import uag.computo.movil.mobilesecureapp.utils.EvidenceStorage
import uag.computo.movil.mobilesecureapp.utils.ExifUtils
import uag.computo.movil.mobilesecureapp.utils.PermissionUtils
import java.io.File
import java.util.Locale

class CaptureEvidenceActivity : AppCompatActivity() {

    private lateinit var binding: ActivityCaptureEvidenceBinding
    private val viewModel: EvidenceViewModel by viewModels {
        EvidenceViewModelFactory(application)
    }
    private val sensorViewModel: SensorViewModel by viewModels()

    private var capturedImagePath: String? = null
    private var currentLocation: Location? = null
    private var capturedExifData: ExifMetadata = ExifMetadata()
    private var isSaving = false

    private val captureImageLauncher = registerForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success ->
        if (success) {
            val path = capturedImagePath
            if (!path.isNullOrBlank() && File(path).exists()) {
                processCapturedImage(path)
            } else {
                discardCapturedImage()
                showError("La fotografía fue capturada, pero no se encontró el archivo.")
            }
        } else {
            discardCapturedImage()
            showError("La captura de la fotografía fue cancelada.")
        }
    }

    private val permissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val cameraGranted = permissions[Manifest.permission.CAMERA] == true
        val locationGranted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true

        if (cameraGranted) {
            binding.btnTakePhoto.isEnabled = true
        } else {
            binding.btnTakePhoto.isEnabled = false
            showPermissionDeniedDialog("MobileSecureApp necesita permiso de cámara para capturar evidencias.")
        }

        if (locationGranted) {
            getCurrentLocation()
        } else {
            binding.tvLocationInfo.text = "📍 Ubicación no disponible"
            binding.tvLocationInfo.visibility = View.VISIBLE
        }
    }

    private val cameraPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            binding.btnTakePhoto.isEnabled = true
            openCamera()
        } else {
            binding.btnTakePhoto.isEnabled = false
            showPermissionDeniedDialog("El permiso de cámara es necesario para capturar una evidencia.")
        }
    }

    private val locationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val granted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true

        if (granted) {
            getCurrentLocation()
        } else {
            binding.tvLocationInfo.text = "📍 Ubicación no disponible"
            binding.tvLocationInfo.visibility = View.VISIBLE
            binding.btnRetryLocation.visibility = View.VISIBLE
            Toast.makeText(this, "Puedes continuar sin registrar la ubicación.", Toast.LENGTH_LONG).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityCaptureEvidenceBinding.inflate(layoutInflater)
        setContentView(binding.root)

        sensorViewModel.initialize(this)

        setupToolbar()
        setupListeners()
        observeUiState()
        checkPermissions()
    }

    override fun onResume() {
        super.onResume()
        sensorViewModel.startListening()
        if (PermissionUtils.hasLocationPermissions(this)) {
            getCurrentLocation()
        }
    }

    override fun onPause() {
        sensorViewModel.stopListening()
        super.onPause()
    }

    private fun setupToolbar() {
        setSupportActionBar(binding.toolbar)
        supportActionBar?.apply {
            title = "Capturar evidencia"
            setDisplayHomeAsUpEnabled(true)
        }
        binding.toolbar.setNavigationOnClickListener {
            if (!isSaving) {
                discardCapturedImage()
                finish()
            }
        }
    }

    private fun setupListeners() {
        binding.btnTakePhoto.setOnClickListener {
            if (PermissionUtils.hasCameraPermissions(this)) {
                openCamera()
            } else {
                requestCameraPermission()
            }
        }

        binding.btnSaveEvidence.setOnClickListener {
            saveEvidence()
        }

        binding.btnRetryLocation.setOnClickListener {
            requestLocation()
        }
    }

    private fun checkPermissions() {
        val cameraGranted = PermissionUtils.hasCameraPermissions(this)
        val locationGranted = PermissionUtils.hasLocationPermissions(this)

        when {
            cameraGranted && locationGranted -> {
                binding.btnTakePhoto.isEnabled = true
                getCurrentLocation()
            }
            !cameraGranted && !locationGranted -> {
                permissionLauncher.launch(
                    arrayOf(
                        Manifest.permission.CAMERA,
                        Manifest.permission.ACCESS_FINE_LOCATION,
                        Manifest.permission.ACCESS_COARSE_LOCATION
                    )
                )
            }
            !cameraGranted -> {
                requestCameraPermission()
            }
            else -> {
                binding.btnTakePhoto.isEnabled = true
                requestLocation()
            }
        }
    }

    private fun requestCameraPermission() {
        cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
    }

    private fun requestLocation() {
        if (PermissionUtils.hasLocationPermissions(this)) {
            getCurrentLocation()
        } else {
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    private fun showPermissionDeniedDialog(message: String) {
        val permanentlyDenied = !shouldShowRequestPermissionRationale(Manifest.permission.CAMERA)

        if (permanentlyDenied) {
            AlertDialog.Builder(this)
                .setTitle("Permiso requerido")
                .setMessage("$message\n\nEl permiso fue bloqueado. Puedes habilitarlo nuevamente desde la configuración de la aplicación.")
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Abrir configuración") { _, _ ->
                    openAppSettings()
                }
                .show()
        } else {
            AlertDialog.Builder(this)
                .setTitle("Permiso de cámara")
                .setMessage(message)
                .setNegativeButton("Cancelar", null)
                .setPositiveButton("Conceder permiso") { _, _ ->
                    requestCameraPermission()
                }
                .show()
        }
    }

    private fun openAppSettings() {
        try {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:$packageName"))
            startActivity(intent)
        } catch (e: Exception) {
            Toast.makeText(this, "No fue posible abrir la configuración.", Toast.LENGTH_SHORT).show()
        }
    }

    private fun openCamera() {
        try {
            discardCapturedImage()
            val imageFile = EvidenceStorage.createEvidenceFile(this)
            val imageUri = FileProvider.getUriForFile(
                this,
                "${applicationContext.packageName}.fileprovider",
                imageFile
            )
            capturedImagePath = imageFile.absolutePath
            android.util.Log.d("CaptureEvidence", "Nueva imagen: ${imageFile.absolutePath}")
            captureImageLauncher.launch(imageUri)
        } catch (e: Exception) {
            discardCapturedImage()
            showError("No fue posible abrir la cámara: ${e.message}")
        }
    }

    private fun processCapturedImage(imagePath: String) {
        try {
            val imageFile = File(imagePath)
            if (!imageFile.exists()) {
                throw IllegalStateException("La imagen no existe.")
            }

            currentLocation?.let { location ->
                ExifUtils.writeGpsLocation(
                    imageFile,
                    location.latitude,
                    location.longitude,
                    location.altitude
                )
            }

            val bitmap = android.graphics.BitmapFactory.decodeFile(imageFile.absolutePath)
            if (bitmap == null) {
                throw IllegalStateException("No fue posible leer la fotografía.")
            }

            binding.ivPreview.setImageBitmap(bitmap)
            binding.ivPreview.visibility = View.VISIBLE
            binding.btnTakePhoto.text = "📷 Tomar otra foto"

            capturedExifData = ExifUtils.extractExifData(this, imagePath)
            updateExifInfo(capturedExifData)
            updateSensorInfo()

            binding.btnSaveEvidence.isEnabled = true
            Toast.makeText(this, "✅ Imagen y metadatos analizados", Toast.LENGTH_SHORT).show()

        } catch (e: Exception) {
            discardCapturedImage()
            showError("Error al procesar la fotografía: ${e.message}")
        }
    }

    private fun updateExifInfo(exifData: ExifMetadata) {
        val info = StringBuilder()

        exifData.make?.let { info.append("📷 Fabricante: $it\n") }
        exifData.model?.let { info.append("📸 Modelo: $it\n") }
        exifData.dateTimeOriginal?.let { info.append("🕐 Original: $it\n") }
        exifData.exposureTime?.let { info.append("⏱ Exposición: $it\n") }
        exifData.fNumber?.let { info.append("🔆 Apertura: f/$it\n") }
        exifData.isoSpeed?.let { info.append("🎞 ISO: $it\n") }
        exifData.focalLength?.let { info.append("🔭 Distancia focal: $it mm\n") }

        if (exifData.width > 0 && exifData.height > 0) {
            info.append("📐 Resolución: ${exifData.width} × ${exifData.height}\n")
        }

        if (exifData.gpsLatitude != null && exifData.gpsLongitude != null) {
            info.append("📍 GPS EXIF: ${exifData.gpsLatitude}, ${exifData.gpsLongitude}\n")
        }

        binding.tvExifInfo.text = if (info.isNotBlank()) {
            info.toString().trim()
        } else {
            "Sin datos EXIF disponibles"
        }
        binding.tvExifInfo.visibility = View.VISIBLE
    }

    private fun updateSensorInfo() {
        val data = sensorViewModel.sensorValues.value
        if (data != null) {
            val existing = binding.tvExifInfo.text.toString()
            val sensorText = buildString {
                append("\n\n📱 Acelerómetro\n")
                append("X: ${String.format(Locale.getDefault(), "%.2f", data.x)}\n")
                append("Y: ${String.format(Locale.getDefault(), "%.2f", data.y)}\n")
                append("Z: ${String.format(Locale.getDefault(), "%.2f", data.z)}\n")
                append("Magnitud: ${String.format(Locale.getDefault(), "%.2f", data.magnitude)}\n")
                append("Estado: ${data.status}\n")
                append("Máxima: ${String.format(Locale.getDefault(), "%.2f", sensorViewModel.maxAcceleration.value ?: 0f)}\n")
                append("Muestras: ${sensorViewModel.sampleCount.value ?: 0}")
            }
            binding.tvExifInfo.text = existing + sensorText
        }
    }

    private fun getCurrentLocation() {
        if (!PermissionUtils.hasLocationPermissions(this)) {
            requestLocation()
            return
        }

        val client = LocationServices.getFusedLocationProviderClient(this)
        client.lastLocation
            .addOnSuccessListener { location ->
                if (location != null) {
                    currentLocation = location
                    binding.tvLocationInfo.text = String.format(
                        Locale.getDefault(),
                        "📍 %.6f, %.6f • Precisión %.0fm",
                        location.latitude,
                        location.longitude,
                        location.accuracy
                    )
                    binding.tvLocationInfo.visibility = View.VISIBLE
                    binding.btnRetryLocation.visibility = View.GONE
                } else {
                    binding.tvLocationInfo.text = "📍 Ubicación no disponible"
                    binding.tvLocationInfo.visibility = View.VISIBLE
                    binding.btnRetryLocation.visibility = View.VISIBLE
                }
            }
            .addOnFailureListener {
                binding.tvLocationInfo.text = "📍 No se pudo obtener la ubicación"
                binding.tvLocationInfo.visibility = View.VISIBLE
                binding.btnRetryLocation.visibility = View.VISIBLE
            }
    }

    private fun saveEvidence() {
        if (isSaving) return

        val path = capturedImagePath
        if (path.isNullOrBlank()) {
            showError("No hay ninguna fotografía capturada.")
            return
        }

        val imageFile = File(path)
        if (!imageFile.exists()) {
            showError("La fotografía ya no está disponible.")
            capturedImagePath = null
            binding.btnSaveEvidence.isEnabled = false
            return
        }

        isSaving = true
        binding.btnSaveEvidence.isEnabled = false
        binding.progressBar.visibility = View.VISIBLE
        binding.btnTakePhoto.isEnabled = false

        val description = binding.etDescription.text?.toString()?.trim().orEmpty()
        val sensor = sensorViewModel.sensorValues.value

        val sensorData = SensorData(
            x = sensor?.x?.toDouble() ?: 0.0,
            y = sensor?.y?.toDouble() ?: 0.0,
            z = sensor?.z?.toDouble() ?: 0.0,
            magnitude = sensor?.magnitude?.toDouble() ?: 0.0,
            status = sensor?.status ?: "No disponible",
            maxAcceleration = (sensorViewModel.maxAcceleration.value ?: 0f).toDouble(),
            sampleCount = sensorViewModel.sampleCount.value ?: 0
        )

        viewModel.saveEvidence(
            imagePath = path,
            location = currentLocation,
            exifData = capturedExifData,
            description = description,
            sensorData = sensorData
        )
    }

    private fun observeUiState() {
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                viewModel.uiState.collect { state ->
                    // Ocultar progress cuando no está guardando
                    if (!state.isImageSaved && !state.syncInProgress) {
                        binding.progressBar.visibility = View.GONE
                    }

                    // Mostrar mensajes de estado
                    state.apiSyncStatus?.let { message ->
                        Toast.makeText(this@CaptureEvidenceActivity, message, Toast.LENGTH_LONG).show()
                        viewModel.clearSaveState()

                        // Si la sincronización fue exitosa o falló, habilitar UI
                        isSaving = false
                        binding.btnSaveEvidence.isEnabled = capturedImagePath != null
                        binding.btnTakePhoto.isEnabled = true
                        binding.progressBar.visibility = View.GONE
                    }

                    state.errorMessage?.let { message ->
                        showError(message)
                        viewModel.clearSaveState()
                        isSaving = false
                        binding.btnSaveEvidence.isEnabled = capturedImagePath != null
                        binding.btnTakePhoto.isEnabled = true
                        binding.progressBar.visibility = View.GONE
                    }

                    // Cuando la imagen se guarda correctamente
                    if (state.isImageSaved) {
                        Toast.makeText(
                            this@CaptureEvidenceActivity,
                            "✅ Evidencia guardada correctamente",
                            Toast.LENGTH_SHORT
                        ).show()

                        // Esperar un momento para mostrar el progreso
                        lifecycleScope.launch {
                            delay(500)
                            releaseCapturedImageReference()
                            sensorViewModel.stopListening()

                            // Ir a la lista de evidencias
                            val intent = Intent(this@CaptureEvidenceActivity, EvidenceListActivity::class.java)
                            intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                            startActivity(intent)
                            finish()
                        }
                    }
                }
            }
        }
    }

    private fun discardCapturedImage() {
        capturedImagePath?.let { path ->
            try {
                val file = File(path)
                if (file.exists()) {
                    file.delete()
                }
            } catch (e: Exception) {
                android.util.Log.e("CaptureEvidence", "No fue posible eliminar temporal", e)
            }
        }
        capturedImagePath = null
        binding.btnSaveEvidence.isEnabled = false
    }

    private fun releaseCapturedImageReference() {
        capturedImagePath = null
        binding.btnSaveEvidence.isEnabled = false
        binding.progressBar.visibility = View.GONE
        isSaving = false
    }

    private fun showError(message: String) {
        AlertDialog.Builder(this)
            .setTitle("Error")
            .setMessage(message)
            .setPositiveButton("Aceptar", null)
            .show()
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (!isSaving) {
            discardCapturedImage()
            super.onBackPressed()
        }
    }
}