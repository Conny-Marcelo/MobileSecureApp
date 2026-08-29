package uag.computo.movil.mobilesecureapp.ui.evidence

import android.graphics.BitmapFactory
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.recyclerview.widget.DiffUtil
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.card.MaterialCardView
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import uag.computo.movil.mobilesecureapp.R
import uag.computo.movil.mobilesecureapp.data.model.Evidence
import uag.computo.movil.mobilesecureapp.utils.EncryptionUtils
import uag.computo.movil.mobilesecureapp.utils.EvidenceSecurityHelper
import uag.computo.movil.mobilesecureapp.utils.EvidenceStorage
import java.text.SimpleDateFormat
import java.util.Locale

class EvidenceListAdapter(
    private val onItemClick: (Evidence) -> Unit,
    private val onItemDelete: (Evidence) -> Unit,
    private var isAdminMode: Boolean = false
) : RecyclerView.Adapter<EvidenceListAdapter.EvidenceViewHolder>() {

    private var items: List<Evidence> = emptyList()

    private val dateFormat =
        SimpleDateFormat("dd/MM/yyyy HH:mm", Locale.getDefault())

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): EvidenceViewHolder {

        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_evidence, parent, false)

        return EvidenceViewHolder(view)
    }

    override fun onBindViewHolder(
        holder: EvidenceViewHolder,
        position: Int
    ) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size

    fun submitList(newItems: List<Evidence>) {

        val diffCallback = EvidenceDiffCallback(
            oldItems = items,
            newItems = newItems
        )

        val diffResult = DiffUtil.calculateDiff(diffCallback)

        items = newItems

        diffResult.dispatchUpdatesTo(this)
    }

    private class EvidenceDiffCallback(
        private val oldItems: List<Evidence>,
        private val newItems: List<Evidence>
    ) : DiffUtil.Callback() {

        override fun getOldListSize(): Int =
            oldItems.size

        override fun getNewListSize(): Int =
            newItems.size

        override fun areItemsTheSame(
            oldItemPosition: Int,
            newItemPosition: Int
        ): Boolean {

            return oldItems[oldItemPosition].id ==
                    newItems[newItemPosition].id
        }

        override fun areContentsTheSame(
            oldItemPosition: Int,
            newItemPosition: Int
        ): Boolean {

            return oldItems[oldItemPosition] ==
                    newItems[newItemPosition]
        }
    }

    inner class EvidenceViewHolder(
        itemView: View
    ) : RecyclerView.ViewHolder(itemView) {

        private val ivEvidence: ImageView =
            itemView.findViewById(R.id.ivEvidence)

        private val tvDate: TextView =
            itemView.findViewById(R.id.tvDate)

        private val tvDescription: TextView =
            itemView.findViewById(R.id.tvDescription)

        private val tvLocation: TextView =
            itemView.findViewById(R.id.tvLocation)

        private val btnDelete: ImageView =
            itemView.findViewById(R.id.btnDelete)

        private val cardRoot: MaterialCardView =
            itemView.findViewById(R.id.cardRoot)

        private val ivSyncStatus: ImageView =
            itemView.findViewById(R.id.ivSyncStatus)

        private val tvIntegrityBadge: TextView =
            itemView.findViewById(R.id.tvIntegrityBadge)

        fun bind(evidence: Evidence) {

            val context = itemView.context

            // ========================================================
            // IMAGEN
            // ========================================================

            loadImageAsync(evidence)

            // ========================================================
            // FECHA
            // ========================================================

            val date = dateFormat.format(
                evidence.timestamp.toDate()
            )

            tvDate.text =
                if (isAdminMode && evidence.userEmail.isNotBlank()) {
                    "$date • 👤 ${evidence.userEmail}"
                } else {
                    date
                }

            // ========================================================
            // DESCRIPCIÓN
            // ========================================================

            if (evidence.description.isNotBlank()) {

                tvDescription.text = evidence.description
                tvDescription.visibility = View.VISIBLE

            } else {

                tvDescription.visibility = View.GONE
            }

            // ========================================================
            // UBICACIÓN
            // ========================================================

            evidence.location?.let { location ->

                tvLocation.text = String.format(
                    Locale.getDefault(),
                    "📍 %.6f, %.6f",
                    location.latitude,
                    location.longitude
                )

                tvLocation.visibility = View.VISIBLE

            } ?: run {

                tvLocation.visibility = View.GONE
            }

            // ========================================================
            // ESTADO DE SINCRONIZACIÓN
            // ========================================================

            if (isAdminMode) {

                ivSyncStatus.visibility = View.GONE

            } else {

                ivSyncStatus.visibility = View.VISIBLE

                if (evidence.synced) {

                    // Evidencia sincronizada
                    ivSyncStatus.setImageResource(
                        R.drawable.ic_sync_success
                    )

                    ivSyncStatus.setColorFilter(
                        context.getColor(
                            android.R.color.holo_green_dark
                        )
                    )

                    android.util.Log.d(
                        "EvidenceAdapter",
                        "✅ Sincronizada: ${evidence.id}"
                    )

                } else {

                    // Evidencia pendiente de sincronización
                    ivSyncStatus.setImageResource(
                        R.drawable.ic_sync_pending
                    )

                    ivSyncStatus.setColorFilter(
                        context.getColor(
                            android.R.color.holo_orange_dark
                        )
                    )

                    android.util.Log.d(
                        "EvidenceAdapter",
                        "⏳ Pendiente: ${evidence.id}"
                    )
                }
            }

            // ========================================================
            // BADGE DE INTEGRIDAD CRIPTOGRÁFICA
            // ========================================================

            if (
                evidence.signature.isNotBlank() &&
                evidence.evidenceHash.isNotBlank() &&
                evidence.imageHash.isNotBlank()
            ) {

                val isValid =
                    EvidenceSecurityHelper.verifyEvidenceIntegrity(
                        evidence
                    )

                if (isValid) {

                    tvIntegrityBadge.text =
                        "✅ Verificada"

                    tvIntegrityBadge.setTextColor(
                        context.getColor(
                            android.R.color.holo_green_dark
                        )
                    )

                } else {

                    tvIntegrityBadge.text =
                        "⚠️ No verificada"

                    tvIntegrityBadge.setTextColor(
                        context.getColor(
                            android.R.color.holo_red_dark
                        )
                    )

                }

            } else {

                tvIntegrityBadge.text =
                    "⚠️ No verificada"

                tvIntegrityBadge.setTextColor(
                    context.getColor(
                        android.R.color.holo_red_dark
                    )
                )
            }

            tvIntegrityBadge.visibility =
                View.VISIBLE

            // ========================================================
            // EVENTOS
            // ========================================================

            cardRoot.setOnClickListener {
                onItemClick(evidence)
            }

            btnDelete.setOnClickListener {
                onItemDelete(evidence)
            }
        }

        // ============================================================
        // CARGA DE IMAGEN
        // ============================================================

        private fun loadImageAsync(evidence: Evidence) {

            // Placeholder inicial
            ivEvidence.setImageResource(
                R.drawable.ic_image_placeholder
            )

            ivEvidence.scaleType =
                ImageView.ScaleType.CENTER_INSIDE

            // En modo administrador no se muestra la imagen local
            if (isAdminMode) {

                ivEvidence.setImageResource(
                    R.drawable.ic_image_not_available
                )

                return
            }

            // Cargar imagen sin bloquear el hilo principal
            CoroutineScope(Dispatchers.Main).launch {

                val imageFile =
                    withContext(Dispatchers.IO) {

                        EvidenceStorage.resolveEvidenceFile(
                            itemView.context,
                            evidence.imageLocalPath
                        )
                    }

                if (
                    imageFile != null &&
                    imageFile.exists()
                ) {

                    try {

                        // Si la imagen está cifrada,
                        // se descifra temporalmente para visualizarla.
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

                        if (
                            fileToShow != null &&
                            fileToShow.exists()
                        ) {
                            val bitmap =
                                withContext(Dispatchers.IO) {
                                    BitmapFactory.decodeFile(
                                        fileToShow.absolutePath
                                    )
                                }

                            // El archivo JPG descifrado es temporal.
                            // El archivo .enc original nunca se elimina.
                            if (imageFile.extension.equals("enc", ignoreCase = true)) {
                                withContext(Dispatchers.IO) {
                                    try {
                                        if (fileToShow != imageFile) {
                                            fileToShow.delete()
                                        }
                                    } catch (e: Exception) {
                                        android.util.Log.w(
                                            "EvidenceAdapter",
                                            "⚠️ No se pudo eliminar archivo temporal descifrado: ${e.message}"
                                        )
                                    }
                                }
                            }

                            if (bitmap != null) {

                                ivEvidence.setImageBitmap(
                                    bitmap
                                )

                                ivEvidence.scaleType =
                                    ImageView.ScaleType.CENTER_CROP
                            }
                        }

                    } catch (e: Exception) {

                        android.util.Log.e(
                            "EvidenceAdapter",
                            "❌ Error al cargar imagen: ${e.message}",
                            e
                        )
                    }
                }
            }
        }
    }
}