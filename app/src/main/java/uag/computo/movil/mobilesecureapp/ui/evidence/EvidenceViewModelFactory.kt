package uag.computo.movil.mobilesecureapp.ui.evidence

import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider

class EvidenceViewModelFactory(private val application: Application) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(EvidenceViewModel::class.java)) {
            return EvidenceViewModel(application) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}