package uag.computo.movil.mobilesecureapp.ui.admin

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import uag.computo.movil.mobilesecureapp.R
import uag.computo.movil.mobilesecureapp.data.model.AuditEvent
import uag.computo.movil.mobilesecureapp.data.model.Severity
import java.text.SimpleDateFormat
import java.util.Locale

class AuditAdapter : RecyclerView.Adapter<AuditAdapter.AuditViewHolder>() {

    private var items: List<AuditEvent> = emptyList()
    private val dateFormat = SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.getDefault())

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): AuditViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_audit, parent, false)
        return AuditViewHolder(view)
    }

    override fun onBindViewHolder(holder: AuditViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size

    fun submitList(newItems: List<AuditEvent>) {
        items = newItems
        notifyDataSetChanged()
    }

    inner class AuditViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val tvEventType: TextView = itemView.findViewById(R.id.tvEventType)
        private val tvDescription: TextView = itemView.findViewById(R.id.tvDescription)
        private val tvUserEmail: TextView = itemView.findViewById(R.id.tvUserEmail)
        private val tvTimestamp: TextView = itemView.findViewById(R.id.tvTimestamp)
        private val tvSeverity: TextView = itemView.findViewById(R.id.tvSeverity)

        fun bind(event: AuditEvent) {
            // Formatear el tipo de evento para mejor legibilidad
            val eventDisplay = when (event.eventType) {
                "LOGIN_SUCCESS" -> "🔓 Inicio de sesión exitoso"
                "LOGIN_FAILED" -> "🔴 Intento de inicio fallido"
                "LOGOUT" -> "🚪 Cierre de sesión"
                "PHOTO_CAPTURED" -> "📷 Foto capturada"
                "EVIDENCE_SAVED" -> "💾 Evidencia guardada"
                "EVIDENCE_DELETED" -> "🗑️ Evidencia eliminada"
                "EVIDENCE_VIEWED" -> "👁️ Evidencia visualizada"
                "ADMIN_ACCESS" -> "🔑 Acceso de administrador"
                "API_SYNC_SUCCESS" -> "✅ Sincronización exitosa"
                "API_SYNC_FAILED" -> "❌ Error de sincronización"
                "ROLE_ASSIGNED" -> "🔐 Rol asignado"
                else -> event.eventType
            }

            tvEventType.text = eventDisplay
            tvDescription.text = event.description

            // Truncar email si es muy largo
            val email = event.userEmail.take(25)
            tvUserEmail.text = "👤 $email"

            tvTimestamp.text = dateFormat.format(event.timestamp.toDate())

            // Color según severidad
            val color = when (event.severity) {
                Severity.INFO -> android.R.color.holo_blue_dark
                Severity.WARNING -> android.R.color.holo_orange_dark
                Severity.ERROR -> android.R.color.holo_red_dark
                Severity.CRITICAL -> android.R.color.holo_red_dark
            }
            tvSeverity.text = event.severity.name
            tvSeverity.setTextColor(itemView.context.getColor(color))

            // Icono según severidad
            val severityIcon = when (event.severity) {
                Severity.INFO -> "ℹ️"
                Severity.WARNING -> "⚠️"
                Severity.ERROR -> "❌"
                Severity.CRITICAL -> "🔥"
            }
            // Ya lo manejamos con el color
        }
    }
}