package uag.computo.movil.mobilesecureapp.ui.evidence

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import kotlin.math.sqrt

/**
 * ViewModel para gestionar el acelerómetro del dispositivo.
 *
 * Captura:
 * - Valores X, Y, Z del acelerómetro
 * - Magnitud total del movimiento
 * - Estado de movimiento (quieto/moviéndose)
 */
class SensorViewModel : ViewModel(), SensorEventListener {

    // ============================================================
    // PROPIEDADES
    // ============================================================

    private lateinit var sensorManager: SensorManager
    private var accelerometer: Sensor? = null

    private val _sensorValues = MutableLiveData<SensorData>()
    val sensorValues: LiveData<SensorData> = _sensorValues

    private val _isMoving = MutableLiveData(false)
    val isMoving: LiveData<Boolean> = _isMoving

    private val _maxAcceleration = MutableLiveData(0f)
    val maxAcceleration: LiveData<Float> = _maxAcceleration

    private val _sampleCount = MutableLiveData(0)
    val sampleCount: LiveData<Int> = _sampleCount

    // Umbral para detectar movimiento (m/s²)
    private val MOVEMENT_THRESHOLD = 2.0f

    // Filtro de suavizado (factor de suavizado)
    private val SMOOTHING_FACTOR = 0.8f

    private var smoothedX = 0f
    private var smoothedY = 0f
    private var smoothedZ = 0f
    private var maxAccel = 0f
    private var count = 0

    // ============================================================
    // INICIALIZACIÓN
    // ============================================================

    /**
     * Inicializa el sensor de acelerómetro.
     * Debe llamarse desde la Activity/Fragment.
     */
    fun initialize(context: Context) {
        try {
            sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
            accelerometer = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)

            if (accelerometer == null) {
                // Dispositivo sin acelerómetro
                _sensorValues.postValue(
                    SensorData(0f, 0f, 0f, 0f, "No disponible")
                )
            }
        } catch (e: Exception) {
            // Fallback seguro
            _sensorValues.postValue(
                SensorData(0f, 0f, 0f, 0f, "Error: ${e.message}")
            )
        }
    }

    /**
     * Inicia la captura de datos del sensor.
     */
    fun startListening() {
        accelerometer?.let {
            try {
                sensorManager.registerListener(
                    this,
                    it,
                    SensorManager.SENSOR_DELAY_NORMAL
                )
            } catch (e: Exception) {
                // Ignorar errores de registro
            }
        }
    }

    /**
     * Detiene la captura de datos del sensor.
     */
    fun stopListening() {
        try {
            sensorManager.unregisterListener(this)
        } catch (e: Exception) {
            // Ignorar errores
        }
    }

    // ============================================================
    // SENSOR EVENT LISTENER
    // ============================================================

    override fun onSensorChanged(event: SensorEvent?) {
        event?.let {
            if (it.sensor.type == Sensor.TYPE_ACCELEROMETER) {
                val x = it.values[0]
                val y = it.values[1]
                val z = it.values[2]

                // Aplicar filtro de suavizado (Low-pass filter)
                smoothedX = SMOOTHING_FACTOR * smoothedX + (1 - SMOOTHING_FACTOR) * x
                smoothedY = SMOOTHING_FACTOR * smoothedY + (1 - SMOOTHING_FACTOR) * y
                smoothedZ = SMOOTHING_FACTOR * smoothedZ + (1 - SMOOTHING_FACTOR) * z

                // Calcular magnitud total (vectorial)
                val magnitude = sqrt(
                    smoothedX * smoothedX +
                            smoothedY * smoothedY +
                            smoothedZ * smoothedZ
                )

                // Detectar movimiento
                val isMoving = magnitude > MOVEMENT_THRESHOLD

                // Actualizar aceleración máxima
                if (magnitude > maxAccel) {
                    maxAccel = magnitude
                    _maxAcceleration.postValue(maxAccel)
                }

                count++
                _sampleCount.postValue(count)

                // Determinar estado
                val status = when {
                    magnitude > 15.0f -> "Movimiento brusco"
                    magnitude > 8.0f -> "Movimiento fuerte"
                    magnitude > 3.0f -> "Movimiento leve"
                    magnitude > 1.5f -> "Casi quieto"
                    else -> "Quieto"
                }

                _sensorValues.postValue(
                    SensorData(
                        x = smoothedX,
                        y = smoothedY,
                        z = smoothedZ,
                        magnitude = magnitude,
                        status = status
                    )
                )

                _isMoving.postValue(isMoving)
            }
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
        // No se requiere implementación
    }

    // ============================================================
    // MÉTODOS DE CONTROL
    // ============================================================

    /**
     * Reinicia el contador de muestras.
     */
    fun resetCount() {
        count = 0
        _sampleCount.postValue(0)
    }

    /**
     * Reinicia la aceleración máxima registrada.
     */
    fun resetMaxAcceleration() {
        maxAccel = 0f
        _maxAcceleration.postValue(0f)
    }


    // ============================================================
    // DATA CLASS
    // ============================================================

    /**
     * Datos del acelerómetro.
     */
    data class SensorData(
        val x: Float,
        val y: Float,
        val z: Float,
        val magnitude: Float,
        val status: String
    )
}