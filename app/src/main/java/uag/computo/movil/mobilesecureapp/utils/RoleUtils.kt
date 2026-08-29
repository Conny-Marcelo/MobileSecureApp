package uag.computo.movil.mobilesecureapp.utils

import android.app.Activity
import android.widget.Toast
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import uag.computo.movil.mobilesecureapp.data.model.UserRole
import uag.computo.movil.mobilesecureapp.data.model.RoleConstants

object RoleUtils {

    private val firestore = FirebaseFirestore.getInstance()
    private val firebaseAuth = FirebaseAuth.getInstance()

    private var cachedRole: UserRole? = null
    private var cachedUid: String? = null

    suspend fun getCurrentUserRole(): UserRole {
        val currentUser = firebaseAuth.currentUser ?: return UserRole.USER

        if (cachedUid == currentUser.uid && cachedRole != null) {
            return cachedRole!!
        }

        return try {
            val doc = firestore.collection(RoleConstants.COLLECTION_ROLES)
                .document(currentUser.uid)
                .get()
                .await()

            val roleString = doc.getString(RoleConstants.FIELD_ROLE) ?: "USER"
            val role = when (roleString.uppercase()) {
                "ADMIN" -> UserRole.ADMIN
                else -> UserRole.USER
            }

            cachedRole = role
            cachedUid = currentUser.uid
            role
        } catch (e: Exception) {
            UserRole.USER
        }
    }

    suspend fun isCurrentUserAdmin(): Boolean {
        return getCurrentUserRole() == UserRole.ADMIN
    }

    fun clearCache() {
        cachedRole = null
        cachedUid = null
    }

    fun getCurrentUserRoleSync(): UserRole {
        val currentUser = firebaseAuth.currentUser ?: return UserRole.USER

        if (cachedUid == currentUser.uid && cachedRole != null) {
            return cachedRole!!
        }

        var role = UserRole.USER
        var completed = false

        try {
            firestore.collection(RoleConstants.COLLECTION_ROLES)
                .document(currentUser.uid)
                .get()
                .addOnSuccessListener { doc ->
                    val roleString = doc.getString(RoleConstants.FIELD_ROLE) ?: "USER"
                    role = if (roleString.uppercase() == "ADMIN") UserRole.ADMIN else UserRole.USER
                    cachedRole = role
                    cachedUid = currentUser.uid
                    completed = true
                }
                .addOnFailureListener { completed = true }

            var attempts = 0
            while (!completed && attempts < 30) {
                Thread.sleep(100)
                attempts++
            }
        } catch (e: Exception) {
            // Fallback
        }

        return role
    }
}