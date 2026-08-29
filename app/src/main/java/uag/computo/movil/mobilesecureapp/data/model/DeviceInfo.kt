package uag.computo.movil.mobilesecureapp.data.model

import com.google.firebase.firestore.PropertyName

data class DeviceInfo(
    @get:PropertyName("manufacturer") @set:PropertyName("manufacturer")
    var manufacturer: String = android.os.Build.MANUFACTURER,

    @get:PropertyName("model") @set:PropertyName("model")
    var model: String = android.os.Build.MODEL,

    @get:PropertyName("androidVersion") @set:PropertyName("androidVersion")
    var androidVersion: String = android.os.Build.VERSION.RELEASE,

    @get:PropertyName("sdkVersion") @set:PropertyName("sdkVersion")
    var sdkVersion: Int = android.os.Build.VERSION.SDK_INT,

    @get:PropertyName("deviceName") @set:PropertyName("deviceName")
    var deviceName: String = android.os.Build.DEVICE,

    @get:PropertyName("board") @set:PropertyName("board")
    var board: String = android.os.Build.BOARD,

    @get:PropertyName("brand") @set:PropertyName("brand")
    var brand: String = android.os.Build.BRAND,

    @get:PropertyName("hardware") @set:PropertyName("hardware")
    var hardware: String = android.os.Build.HARDWARE,

    @get:PropertyName("product") @set:PropertyName("product")
    var product: String = android.os.Build.PRODUCT
)