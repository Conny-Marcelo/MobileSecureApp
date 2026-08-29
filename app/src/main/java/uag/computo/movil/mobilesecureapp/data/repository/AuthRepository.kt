package uag.computo.movil.mobilesecureapp.data.repository

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException
import com.google.firebase.auth.FirebaseAuthInvalidUserException
import com.google.firebase.auth.FirebaseAuthUserCollisionException
import com.google.firebase.auth.FirebaseAuthWeakPasswordException
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import uag.computo.movil.mobilesecureapp.data.model.User
import uag.computo.movil.mobilesecureapp.data.model.UserRole
import uag.computo.movil.mobilesecureapp.data.model.RoleConstants

class AuthRepository {

    private val firebaseAuth = FirebaseAuth.getInstance()
    private val firestore = FirebaseFirestore.getInstance()

    suspend fun login(email: String, password: String): Result<User> {
        return try {
            val result = firebaseAuth.signInWithEmailAndPassword(email, password).await()
            val firebaseUser = result.user ?: return Result.failure(Exception("No se pudo obtener el usuario."))

            val role = getUserRoleFromFirestore(firebaseUser.uid)

            val user = User(
                uid = firebaseUser.uid,
                email = firebaseUser.email ?: "",
                displayName = firebaseUser.displayName ?: "",
                role = role
            )

            // Registrar evento de login
            val auditRepo = AuditRepository()
            auditRepo.logEvent(
                eventType = "LOGIN_SUCCESS",
                description = "Inicio de sesión exitoso",
                metadata = mapOf("email" to user.email, "role" to role.name)
            )

            Result.success(user)
        } catch (e: FirebaseAuthInvalidUserException) {
            Result.failure(Exception("Usuario no encontrado. Verifica tu correo."))
        } catch (e: FirebaseAuthInvalidCredentialsException) {
            val auditRepo = AuditRepository()
            auditRepo.logEvent(
                eventType = "LOGIN_FAILED",
                description = "Intento de inicio de sesión fallido",
                severity = uag.computo.movil.mobilesecureapp.data.model.Severity.WARNING,
                metadata = mapOf("email" to email)
            )
            Result.failure(Exception("Contraseña incorrecta."))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun register(email: String, password: String): Result<User> {
        return try {
            val result = firebaseAuth.createUserWithEmailAndPassword(email, password).await()
            val firebaseUser = result.user ?: return Result.failure(Exception("No se pudo crear el usuario."))

            createUserRoleDocument(firebaseUser.uid, firebaseUser.email ?: "")

            val user = User(
                uid = firebaseUser.uid,
                email = firebaseUser.email ?: "",
                displayName = firebaseUser.displayName ?: "",
                role = UserRole.USER
            )

            val auditRepo = AuditRepository()
            auditRepo.logEvent(
                eventType = "ROLE_ASSIGNED",
                description = "Nueva cuenta creada con rol USER",
                metadata = mapOf("email" to user.email, "role" to "USER")
            )

            Result.success(user)
        } catch (e: FirebaseAuthWeakPasswordException) {
            Result.failure(Exception("La contraseña es demasiado débil. Usa al menos 6 caracteres."))
        } catch (e: FirebaseAuthInvalidCredentialsException) {
            Result.failure(Exception("El correo electrónico no es válido."))
        } catch (e: FirebaseAuthUserCollisionException) {
            Result.failure(Exception("Este correo ya está registrado."))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private suspend fun createUserRoleDocument(uid: String, email: String) {
        try {
            val data = mapOf(
                RoleConstants.FIELD_UID to uid,
                RoleConstants.FIELD_EMAIL to email,
                RoleConstants.FIELD_ROLE to UserRole.USER.name,
                RoleConstants.FIELD_CREATED_AT to com.google.firebase.Timestamp.now()
            )
            firestore.collection(RoleConstants.COLLECTION_ROLES)
                .document(uid)
                .set(data)
                .await()
        } catch (e: Exception) {
            // No lanzamos excepción para no interrumpir el registro
        }
    }

    private suspend fun getUserRoleFromFirestore(uid: String): UserRole {
        return try {
            val doc = firestore.collection(RoleConstants.COLLECTION_ROLES)
                .document(uid)
                .get()
                .await()

            val roleString = doc.getString(RoleConstants.FIELD_ROLE) ?: "USER"
            when (roleString.uppercase()) {
                "ADMIN" -> UserRole.ADMIN
                else -> UserRole.USER
            }
        } catch (e: Exception) {
            UserRole.USER
        }
    }

    fun getCurrentUser(): User? {
        val firebaseUser = firebaseAuth.currentUser ?: return null
        return User(
            uid = firebaseUser.uid,
            email = firebaseUser.email ?: "",
            displayName = firebaseUser.displayName ?: "",
            role = UserRole.USER
        )
    }

    fun logout() {
        firebaseAuth.signOut()
    }
}