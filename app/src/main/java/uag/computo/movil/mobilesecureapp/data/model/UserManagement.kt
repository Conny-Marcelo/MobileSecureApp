package uag.computo.movil.mobilesecureapp.data.model

data class UserManagement(
    val uid: String = "",
    val email: String = "",
    val displayName: String = "",
    val role: String = "USER",
    val createdAt: String = "",
    val isActive: Boolean = true
)

data class UpdateRoleRequest(
    val uid: String,
    val email: String,
    val role: String
)

data class DeleteUserRequest(
    val uid: String,
    val email: String
)