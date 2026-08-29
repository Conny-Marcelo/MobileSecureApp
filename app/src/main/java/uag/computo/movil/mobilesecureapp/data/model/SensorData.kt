package uag.computo.movil.mobilesecureapp.data.model

import com.google.firebase.firestore.PropertyName

data class SensorData(
    @get:PropertyName("x") @set:PropertyName("x")
    var x: Double = 0.0,

    @get:PropertyName("y") @set:PropertyName("y")
    var y: Double = 0.0,

    @get:PropertyName("z") @set:PropertyName("z")
    var z: Double = 0.0,

    @get:PropertyName("magnitude") @set:PropertyName("magnitude")
    var magnitude: Double = 0.0,

    @get:PropertyName("status") @set:PropertyName("status")
    var status: String = "",

    @get:PropertyName("maxAcceleration") @set:PropertyName("maxAcceleration")
    var maxAcceleration: Double = 0.0,

    @get:PropertyName("sampleCount") @set:PropertyName("sampleCount")
    var sampleCount: Int = 0
)