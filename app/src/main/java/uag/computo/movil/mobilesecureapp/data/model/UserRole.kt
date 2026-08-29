package uag.computo.movil.mobilesecureapp.data.model

enum class UserRole {
    USER,
    ADMIN
}

object RoleConstants {
    const val COLLECTION_ROLES = "user_roles"
    const val FIELD_ROLE = "role"
    const val FIELD_UID = "uid"
    const val FIELD_EMAIL = "email"
    const val FIELD_CREATED_AT = "createdAt"
}