package uag.computo.movil.mobilesecureapp.data.model

data class User(
    val uid: String = "",
    val email: String = "",
    val displayName: String = "",
    val role: UserRole = UserRole.USER
)
