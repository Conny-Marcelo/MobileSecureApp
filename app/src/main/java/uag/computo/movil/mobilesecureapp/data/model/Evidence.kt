package uag.computo.movil.mobilesecureapp.data.model

import com.google.firebase.Timestamp
import com.google.firebase.firestore.GeoPoint
import com.google.firebase.firestore.PropertyName

data class Evidence(
    @get:PropertyName("id") @set:PropertyName("id")
    var id: String = "",

    @get:PropertyName("userId") @set:PropertyName("userId")
    var userId: String = "",

    @get:PropertyName("userEmail") @set:PropertyName("userEmail")
    var userEmail: String = "",

    @get:PropertyName("imageLocalPath") @set:PropertyName("imageLocalPath")
    var imageLocalPath: String = "",

    @get:PropertyName("timestamp") @set:PropertyName("timestamp")
    var timestamp: Timestamp = Timestamp.now(),

    @get:PropertyName("location") @set:PropertyName("location")
    var location: GeoPoint? = null,

    @get:PropertyName("deviceInfo") @set:PropertyName("deviceInfo")
    var deviceInfo: DeviceInfo = DeviceInfo(),

    @get:PropertyName("exifData") @set:PropertyName("exifData")
    var exifData: ExifMetadata = ExifMetadata(),

    @get:PropertyName("sensorData") @set:PropertyName("sensorData")
    var sensorData: SensorData = SensorData(),

    @get:PropertyName("description") @set:PropertyName("description")
    var description: String = "",

    @get:PropertyName("synced") @set:PropertyName("synced")
    var synced: Boolean = false,

    @get:PropertyName("isEncrypted") @set:PropertyName("isEncrypted")
    var isEncrypted: Boolean = false,

    @get:PropertyName("imageHash") @set:PropertyName("imageHash")
    var imageHash: String = "",

    @get:PropertyName("evidenceHash") @set:PropertyName("evidenceHash")
    var evidenceHash: String = "",

    @get:PropertyName("signature") @set:PropertyName("signature")
    var signature: String = "",

    @get:PropertyName("verified") @set:PropertyName("verified")
    var verified: Boolean = false
)