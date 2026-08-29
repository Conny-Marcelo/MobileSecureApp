package uag.computo.movil.mobilesecureapp.utils

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKeys

object SecurityUtils {

    private const val PREFS_NAME = "secure_prefs"
    private var encryptedPrefs: SharedPreferences? = null
    private var isInitialized = false

    fun initialize(context: Context) {
        if (isInitialized) return

        try {
            val masterKeyAlias = MasterKeys.getOrCreate(MasterKeys.AES256_GCM_SPEC)
            encryptedPrefs = EncryptedSharedPreferences.create(
                PREFS_NAME,
                masterKeyAlias,
                context,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            )
            isInitialized = true
        } catch (e: Exception) {
            encryptedPrefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            isInitialized = true
        }
    }

    private fun getPrefs(): SharedPreferences {
        if (!isInitialized || encryptedPrefs == null) {
            throw IllegalStateException("SecurityUtils no ha sido inicializado.")
        }
        return encryptedPrefs!!
    }

    fun putString(key: String, value: String): Boolean {
        return try {
            getPrefs().edit().putString(key, value).apply()
            true
        } catch (e: Exception) {
            false
        }
    }

    fun getString(key: String, defaultValue: String? = null): String? {
        return try {
            getPrefs().getString(key, defaultValue)
        } catch (e: Exception) {
            defaultValue
        }
    }

    fun remove(key: String): Boolean {
        return try {
            getPrefs().edit().remove(key).apply()
            true
        } catch (e: Exception) {
            false
        }
    }

    fun clearAll(): Boolean {
        return try {
            getPrefs().edit().clear().apply()
            true
        } catch (e: Exception) {
            false
        }
    }
}