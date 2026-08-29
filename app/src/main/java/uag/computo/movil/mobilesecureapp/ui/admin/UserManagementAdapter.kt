package uag.computo.movil.mobilesecureapp.ui.admin

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.button.MaterialButton
import uag.computo.movil.mobilesecureapp.R
import uag.computo.movil.mobilesecureapp.data.model.UserManagement

class UserManagementAdapter(
    private val onRoleChange: (UserManagement, String) -> Unit,
    private val onDeleteUser: (UserManagement) -> Unit
) : RecyclerView.Adapter<UserManagementAdapter.UserViewHolder>() {

    private var items: List<UserManagement> = emptyList()

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): UserViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(R.layout.item_user_management, parent, false)
        return UserViewHolder(view)
    }

    override fun onBindViewHolder(holder: UserViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount(): Int = items.size

    fun submitList(newItems: List<UserManagement>) {
        items = newItems
        notifyDataSetChanged()
    }

    inner class UserViewHolder(itemView: View) : RecyclerView.ViewHolder(itemView) {
        private val tvEmail: TextView = itemView.findViewById(R.id.tvUserEmail)
        private val tvUid: TextView = itemView.findViewById(R.id.tvUserUid)
        private val tvRole: TextView = itemView.findViewById(R.id.tvUserRole)
        private val btnMakeAdmin: MaterialButton = itemView.findViewById(R.id.btnMakeAdmin)
        private val btnMakeUser: MaterialButton = itemView.findViewById(R.id.btnMakeUser)
        private val btnDelete: ImageButton = itemView.findViewById(R.id.btnDeleteUser)

        fun bind(user: UserManagement) {
            tvEmail.text = user.email
            tvUid.text = "UID: ${user.uid.take(12)}..."

            // Mostrar rol con color
            when (user.role.uppercase()) {
                "ADMIN" -> {
                    tvRole.text = "🔑 Administrador"
                    tvRole.setTextColor(itemView.context.getColor(android.R.color.holo_blue_dark))
                }
                else -> {
                    tvRole.text = "👤 Usuario"
                    tvRole.setTextColor(itemView.context.getColor(android.R.color.holo_green_dark))
                }
            }

            // Botones de cambio de rol
            btnMakeAdmin.setOnClickListener {
                if (user.role.uppercase() != "ADMIN") {
                    onRoleChange(user, "ADMIN")
                }
            }

            btnMakeUser.setOnClickListener {
                if (user.role.uppercase() != "USER") {
                    onRoleChange(user, "USER")
                }
            }

            // Botón eliminar
            btnDelete.setOnClickListener {
                onDeleteUser(user)
            }
        }
    }
}