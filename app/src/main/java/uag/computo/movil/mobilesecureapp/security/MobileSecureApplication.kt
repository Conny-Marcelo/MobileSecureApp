package uag.computo.movil.mobilesecureapp.security

import android.app.Application
import uag.computo.movil.mobilesecureapp.utils.SecurityUtils

class MobileSecureApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        SecurityUtils.initialize(this)
    }
}