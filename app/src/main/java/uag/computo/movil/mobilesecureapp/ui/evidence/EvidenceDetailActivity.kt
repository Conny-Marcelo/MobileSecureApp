package uag.computo.movil.mobilesecureapp.ui.evidence

import android.graphics.BitmapFactory
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import uag.computo.movil.mobilesecureapp.R
import uag.computo.movil.mobilesecureapp.data.model.Evidence
import uag.computo.movil.mobilesecureapp.data.repository.EvidenceRepository
import uag.computo.movil.mobilesecureapp.databinding.ActivityEvidenceDetailBinding
import uag.computo.movil.mobilesecureapp.utils.EncryptionUtils
import uag.computo.movil.mobilesecureapp.utils.EvidenceSecurityHelper
import uag.computo.movil.mobilesecureapp.utils.EvidenceStorage
import uag.computo.movil.mobilesecureapp.utils.RoleUtils
import java.text.SimpleDateFormat
import java.util.Locale

class EvidenceDetailActivity : AppCompatActivity() {

    private lateinit var binding: ActivityEvidenceDetailBinding

    private val repository = EvidenceRepository()

    private val dateFormat =
        SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.getDefault())

    private var evidenceId: String? = null
    private var isAdmin = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivityEvidenceDetailBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupToolbar()

        evidenceId = intent.getStringExtra(EXTRA_EVIDENCE_ID)

        if (evidenceId.isNullOrBlank()) {
            Toast.makeText(
                this,
                "Evidencia no encontrada.",
                Toast.LENGTH_LONG
            ).show()

            finish()
            return
        }

        loadEvidence()
    }

    private fun setupToolbar() {
        setSupportActionBar(binding.toolbar)

        supportActionBar?.setDisplayHomeAsUpEnabled(true)

        binding.toolbar.setNavigationOnClickListener {
            finish()
        }
    }

    private fun loadEvidence() {
        lifecycleScope.launch {

            isAdmin = RoleUtils.isCurrentUserAdmin()

            supportActionBar?.title =
                if (isAdmin) {
                    "Detalle administrativo"
                } else {
                    "Detalle de evidencia"
                }

            val result = repository.getEvidenceById(evidenceId!!)

            result.onSuccess { evidence ->

                displayEvidence(evidence)
                verifyEvidenceIntegrity(evidence)

            }.onFailure { exception ->

                Toast.makeText(
                    this@EvidenceDetailActivity,
                    exception.message
                        ?: "No fue posible cargar la evidencia.",
                    Toast.LENGTH_LONG
                ).show()

                finish()
            }
        }
    }

    private fun verifyEvidenceIntegrity(evidence: Evidence) {

        val isValid =
            EvidenceSecurityHelper.verifyEvidenceIntegrity(evidence)

        if (isValid) {

            binding.tvIntegrityStatus.text =
                "✅ Evidencia verificada"

            binding.tvIntegrityStatus.setTextColor(
                getColor(android.R.color.holo_green_dark)
            )

        } else {

            binding.tvIntegrityStatus.text =
                "⚠️ Integridad no verificada"

            binding.tvIntegrityStatus.setTextColor(
                getColor(android.R.color.holo_orange_dark)
            )
        }

        binding.tvIntegrityStatus.visibility = View.VISIBLE
    }

    private fun displayEvidence(evidence: Evidence) {

        loadImageAsync(evidence)

        binding.tvDate.text =
            dateFormat.format(evidence.timestamp.toDate())

        if (evidence.description.isNotBlank()) {

            binding.tvDescription.text =
                evidence.description

            binding.tvDescription.visibility =
                View.VISIBLE

        } else {

            binding.tvDescription.visibility =
                View.GONE
        }

        displayLocation(evidence)
        displayDeviceInformation(evidence)
        displaySensorInformation(evidence)
        displayExifInformation(evidence)
        displaySecurityInfo(evidence)

        if (isAdmin) {

            binding.tvUserInfo.visibility =
                View.VISIBLE

            binding.tvUserInfo.text =
                "👤 Usuario: ${evidence.userEmail}\n" +
                        "🆔 ID: ${evidence.userId}"

        } else {

            binding.tvUserInfo.visibility =
                View.GONE
        }
    }

    private fun loadImageAsync(evidence: Evidence) {

        if (isAdmin) {

            binding.ivEvidence.setImageResource(
                R.drawable.ic_image_not_available
            )

            binding.tvImageNotAvailable.text =
                "🔒 Imagen no disponible para administradores"

            binding.tvImageNotAvailable.visibility =
                View.VISIBLE

            return
        }

        lifecycleScope.launch {

            try {

                val imageFile = withContext(Dispatchers.IO) {

                    EvidenceStorage.resolveEvidenceFile(
                        this@EvidenceDetailActivity,
                        evidence.imageLocalPath
                    )
                }

                if (imageFile != null && imageFile.exists()) {

                    val fileToShow =
                        if (imageFile.extension.equals(
                                "enc",
                                ignoreCase = true
                            )
                        ) {

                            withContext(Dispatchers.IO) {
                                EncryptionUtils
                                    .decryptImageFile(imageFile)
                                    .getOrNull()
                            }

                        } else {

                            imageFile
                        }

                    if (fileToShow != null && fileToShow.exists()) {

                        val bitmap =
                            withContext(Dispatchers.IO) {
                                BitmapFactory.decodeFile(
                                    fileToShow.absolutePath
                                )
                            }

                        // El JPG descifrado es temporal.
                        if (imageFile.extension.equals("enc", ignoreCase = true)) {
                            withContext(Dispatchers.IO) {
                                try {
                                    fileToShow.delete()
                                } catch (e: Exception) {
                                    android.util.Log.w(
                                        "EvidenceDetail",
                                        "⚠️ No se pudo eliminar archivo temporal descifrado"
                                    )
                                }
                            }
                        }

                        if (bitmap != null) {

                            binding.ivEvidence.setImageBitmap(bitmap)

                            binding.ivEvidence.scaleType =
                                ImageView.ScaleType.CENTER_CROP

                            binding.tvImageNotAvailable.visibility =
                                View.GONE

                            return@launch
                        }
                    }
                }

                showImageUnavailable(
                    "📱 Imagen no disponible en este dispositivo"
                )

            } catch (e: Exception) {

                showImageUnavailable(
                    "Error al cargar la imagen"
                )
            }
        }
    }

    private fun showImageUnavailable(message: String) {

        binding.ivEvidence.setImageResource(
            R.drawable.ic_image_not_available
        )

        binding.tvImageNotAvailable.text =
            message

        binding.tvImageNotAvailable.visibility =
            View.VISIBLE
    }

    private fun displayLocation(evidence: Evidence) {

        evidence.location?.let {

            binding.tvLocation.text =
                String.format(
                    Locale.getDefault(),
                    "📍 Latitud: %.6f\n📍 Longitud: %.6f",
                    it.latitude,
                    it.longitude
                )

        } ?: run {

            binding.tvLocation.text =
                "📍 Ubicación no disponible"
        }
    }

    private fun displayDeviceInformation(evidence: Evidence) {

        val device = evidence.deviceInfo

        binding.tvDevice.text =
            String.format(
                Locale.getDefault(),
                "📱 Fabricante: %s\n" +
                        "📲 Modelo: %s\n" +
                        "🔧 Android: %s\n" +
                        "⚙️ SDK: %d\n" +
                        "🖥️ Producto: %s",
                device.manufacturer,
                device.model,
                device.androidVersion,
                device.sdkVersion,
                device.product
            )
    }

    private fun displaySensorInformation(evidence: Evidence) {

        val sensor = evidence.sensorData

        val text = buildString {

            append("📱 ACELERÓMETRO\n\n")

            append(
                "X: %.2f\n".format(
                    Locale.getDefault(),
                    sensor.x
                )
            )

            append(
                "Y: %.2f\n".format(
                    Locale.getDefault(),
                    sensor.y
                )
            )

            append(
                "Z: %.2f\n".format(
                    Locale.getDefault(),
                    sensor.z
                )
            )

            append(
                "Magnitud: %.2f\n".format(
                    Locale.getDefault(),
                    sensor.magnitude
                )
            )

            append("Estado: ${sensor.status}\n")

            append(
                "Máxima aceleración: %.2f\n".format(
                    Locale.getDefault(),
                    sensor.maxAcceleration
                )
            )

            append("Muestras: ${sensor.sampleCount}")
        }

        binding.tvSensor.text = text
        binding.tvSensor.visibility = View.VISIBLE
    }

    private fun displayExifInformation(evidence: Evidence) {

        val exif = evidence.exifData

        val info = StringBuilder()

        exif.make?.let {
            info.append("📷 Fabricante: $it\n")
        }

        exif.model?.let {
            info.append("📸 Modelo: $it\n")
        }

        exif.dateTimeOriginal?.let {
            info.append("🕐 Fecha original: $it\n")
        }

        exif.exposureTime?.let {
            info.append("⏱ Tiempo de exposición: $it\n")
        }

        exif.fNumber?.let {
            info.append("🔆 Apertura: f/$it\n")
        }

        exif.isoSpeed?.let {
            info.append("🎞 ISO: $it\n")
        }

        exif.focalLength?.let {
            info.append("🔭 Distancia focal: $it mm\n")
        }

        if (
            exif.gpsLatitude != null &&
            exif.gpsLongitude != null
        ) {
            info.append(
                "📍 GPS EXIF: " +
                        "${exif.gpsLatitude}, " +
                        "${exif.gpsLongitude}\n"
            )
        }

        if (
            exif.width > 0 &&
            exif.height > 0
        ) {
            info.append(
                "🖼 Resolución: " +
                        "${exif.width} × ${exif.height}\n"
            )
        }

        binding.tvExif.text =
            if (info.isNotBlank()) {
                "📷 METADATOS EXIF\n\n${info.toString().trim()}"
            } else {
                "📷 METADATOS EXIF\n\nSin datos EXIF disponibles"
            }

        binding.tvExif.visibility = View.VISIBLE
    }

    private fun displaySecurityInfo(evidence: Evidence) {

        val securityInfo = buildString {

            append("🔐 SEGURIDAD DE LA EVIDENCIA\n\n")

            append(
                "Cifrada: " +
                        if (evidence.isEncrypted) {
                            "✅ Sí"
                        } else {
                            "❌ No"
                        } +
                        "\n"
            )

            append(
                "Firmada: " +
                        if (evidence.signature.isNotBlank()) {
                            "✅ Sí"
                        } else {
                            "❌ No"
                        } +
                        "\n"
            )

            append(
                "Integridad: " +
                        if (evidence.verified) {
                            "✅ Verificada"
                        } else {
                            "⚠️ No verificada"
                        } +
                        "\n"
            )

            append(
                "Hash de imagen: " +
                        if (evidence.imageHash.isNotBlank()) {
                            "${evidence.imageHash.take(16)}..."
                        } else {
                            "No disponible"
                        } +
                        "\n"
            )

            append(
                "Hash de evidencia: " +
                        if (evidence.evidenceHash.isNotBlank()) {
                            "${evidence.evidenceHash.take(16)}..."
                        } else {
                            "No disponible"
                        }
            )
        }

        binding.tvSecurity.text = securityInfo
        binding.tvSecurity.visibility = View.VISIBLE
    }

    companion object {

        const val EXTRA_EVIDENCE_ID =
            "evidence_id"
    }
}
