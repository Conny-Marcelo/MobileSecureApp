package uag.computo.movil.mobilesecureapp.utils

import android.content.Context
import android.net.Uri
import androidx.exifinterface.media.ExifInterface
import uag.computo.movil.mobilesecureapp.data.model.ExifMetadata
import java.io.File

object ExifUtils {

    fun extractExifData(context: Context, imagePath: String): ExifMetadata {
        return try {
            val exifInterface = if (imagePath.startsWith("content://")) {
                val uri = Uri.parse(imagePath)
                context.contentResolver.openFileDescriptor(uri, "r")?.use { descriptor ->
                    ExifInterface(descriptor.fileDescriptor)
                }
            } else {
                val file = File(imagePath)
                if (!file.exists()) return ExifMetadata()
                ExifInterface(file.absolutePath)
            }

            if (exifInterface == null) return ExifMetadata()
            readExif(exifInterface)
        } catch (exception: Exception) {
            exception.printStackTrace()
            ExifMetadata()
        }
    }

    fun writeGpsLocation(imageFile: File, latitude: Double, longitude: Double, altitude: Double) {
        if (!imageFile.exists()) return

        try {
            val exif = ExifInterface(imageFile.absolutePath)
            exif.setLatLong(latitude, longitude)

            if (!altitude.isNaN()) {
                exif.setAttribute(
                    ExifInterface.TAG_GPS_ALTITUDE,
                    decimalToExifRational(kotlin.math.abs(altitude))
                )
                exif.setAttribute(ExifInterface.TAG_GPS_ALTITUDE_REF, if (altitude < 0) "1" else "0")
            }

            exif.saveAttributes()
        } catch (exception: Exception) {
            exception.printStackTrace()
        }
    }

    private fun decimalToExifRational(value: Double): String {
        val denominator = 1000L
        val numerator = (value * denominator).toLong()
        return "$numerator/$denominator"
    }

    private fun readExif(exif: ExifInterface): ExifMetadata {
        val width = exif.getAttributeInt(ExifInterface.TAG_IMAGE_WIDTH, 0)
        val height = exif.getAttributeInt(ExifInterface.TAG_IMAGE_LENGTH, 0)
        val orientation = exif.getAttributeInt(ExifInterface.TAG_ORIENTATION, 0)

        return ExifMetadata(
            make = exif.getAttribute(ExifInterface.TAG_MAKE),
            model = exif.getAttribute(ExifInterface.TAG_MODEL),
            dateTime = exif.getAttribute(ExifInterface.TAG_DATETIME),
            dateTimeOriginal = exif.getAttribute(ExifInterface.TAG_DATETIME_ORIGINAL),
            dateTimeDigitized = exif.getAttribute(ExifInterface.TAG_DATETIME_DIGITIZED),
            exposureTime = exif.getAttribute(ExifInterface.TAG_EXPOSURE_TIME),
            fNumber = exif.getAttribute(ExifInterface.TAG_F_NUMBER),
            isoSpeed = exif.getAttribute(ExifInterface.TAG_PHOTOGRAPHIC_SENSITIVITY),
            exposureMode = exif.getAttribute(ExifInterface.TAG_EXPOSURE_MODE),
            whiteBalance = exif.getAttribute(ExifInterface.TAG_WHITE_BALANCE),
            flash = exif.getAttribute(ExifInterface.TAG_FLASH),
            gpsLatitude = exif.latLong?.getOrNull(0)?.toString(),
            gpsLongitude = exif.latLong?.getOrNull(1)?.toString(),
            gpsAltitude = exif.getAttribute(ExifInterface.TAG_GPS_ALTITUDE),
            gpsTimestamp = exif.getAttribute(ExifInterface.TAG_GPS_DATESTAMP),
            gpsProcessingMethod = exif.getAttribute(ExifInterface.TAG_GPS_PROCESSING_METHOD),
            width = width,
            height = height,
            orientation = orientation,
            focalLength = exif.getAttribute(ExifInterface.TAG_FOCAL_LENGTH),
            aperture = exif.getAttribute(ExifInterface.TAG_APERTURE_VALUE),
            shutterSpeed = exif.getAttribute(ExifInterface.TAG_SHUTTER_SPEED_VALUE),
            brightness = exif.getAttribute(ExifInterface.TAG_BRIGHTNESS_VALUE),
            exposureBias = exif.getAttribute(ExifInterface.TAG_EXPOSURE_BIAS_VALUE),
            maxAperture = exif.getAttribute(ExifInterface.TAG_MAX_APERTURE_VALUE),
            subjectDistance = exif.getAttribute(ExifInterface.TAG_SUBJECT_DISTANCE),
            sensingMethod = exif.getAttribute(ExifInterface.TAG_SENSING_METHOD),
            sceneType = exif.getAttribute(ExifInterface.TAG_SCENE_TYPE),
            colorSpace = exif.getAttribute(ExifInterface.TAG_COLOR_SPACE),
            componentsConfiguration = exif.getAttribute(ExifInterface.TAG_COMPONENTS_CONFIGURATION)
        )
    }
}