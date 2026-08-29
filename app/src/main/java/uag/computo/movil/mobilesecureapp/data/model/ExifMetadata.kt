package uag.computo.movil.mobilesecureapp.data.model

import com.google.firebase.firestore.PropertyName

data class ExifMetadata(
    @get:PropertyName("make") @set:PropertyName("make")
    var make: String? = null,

    @get:PropertyName("model") @set:PropertyName("model")
    var model: String? = null,

    @get:PropertyName("dateTime") @set:PropertyName("dateTime")
    var dateTime: String? = null,

    @get:PropertyName("dateTimeOriginal") @set:PropertyName("dateTimeOriginal")
    var dateTimeOriginal: String? = null,

    @get:PropertyName("dateTimeDigitized") @set:PropertyName("dateTimeDigitized")
    var dateTimeDigitized: String? = null,

    @get:PropertyName("exposureTime") @set:PropertyName("exposureTime")
    var exposureTime: String? = null,

    @get:PropertyName("fNumber") @set:PropertyName("fNumber")
    var fNumber: String? = null,

    @get:PropertyName("isoSpeed") @set:PropertyName("isoSpeed")
    var isoSpeed: String? = null,

    @get:PropertyName("exposureMode") @set:PropertyName("exposureMode")
    var exposureMode: String? = null,

    @get:PropertyName("whiteBalance") @set:PropertyName("whiteBalance")
    var whiteBalance: String? = null,

    @get:PropertyName("flash") @set:PropertyName("flash")
    var flash: String? = null,

    @get:PropertyName("gpsLatitude") @set:PropertyName("gpsLatitude")
    var gpsLatitude: String? = null,

    @get:PropertyName("gpsLongitude") @set:PropertyName("gpsLongitude")
    var gpsLongitude: String? = null,

    @get:PropertyName("gpsAltitude") @set:PropertyName("gpsAltitude")
    var gpsAltitude: String? = null,

    @get:PropertyName("gpsTimestamp") @set:PropertyName("gpsTimestamp")
    var gpsTimestamp: String? = null,

    @get:PropertyName("gpsProcessingMethod") @set:PropertyName("gpsProcessingMethod")
    var gpsProcessingMethod: String? = null,

    @get:PropertyName("width") @set:PropertyName("width")
    var width: Int = 0,

    @get:PropertyName("height") @set:PropertyName("height")
    var height: Int = 0,

    @get:PropertyName("orientation") @set:PropertyName("orientation")
    var orientation: Int = 0,

    @get:PropertyName("focalLength") @set:PropertyName("focalLength")
    var focalLength: String? = null,

    @get:PropertyName("aperture") @set:PropertyName("aperture")
    var aperture: String? = null,

    @get:PropertyName("shutterSpeed") @set:PropertyName("shutterSpeed")
    var shutterSpeed: String? = null,

    @get:PropertyName("brightness") @set:PropertyName("brightness")
    var brightness: String? = null,

    @get:PropertyName("exposureBias") @set:PropertyName("exposureBias")
    var exposureBias: String? = null,

    @get:PropertyName("maxAperture") @set:PropertyName("maxAperture")
    var maxAperture: String? = null,

    @get:PropertyName("subjectDistance") @set:PropertyName("subjectDistance")
    var subjectDistance: String? = null,

    @get:PropertyName("sensingMethod") @set:PropertyName("sensingMethod")
    var sensingMethod: String? = null,

    @get:PropertyName("sceneType") @set:PropertyName("sceneType")
    var sceneType: String? = null,

    @get:PropertyName("colorSpace") @set:PropertyName("colorSpace")
    var colorSpace: String? = null,

    @get:PropertyName("componentsConfiguration") @set:PropertyName("componentsConfiguration")
    var componentsConfiguration: String? = null
)