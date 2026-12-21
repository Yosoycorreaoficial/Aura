package com.example.audio

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import com.example.model.BodyPosture
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.abs
import kotlin.math.log10
import kotlin.math.sqrt

/**
 * Multi-sensor hybrid-space hub combining:
 * - ROTATION_VECTOR: calibrated azimuth (0..360°), pitch tilt (-90..90°), posture hint
 * - ACCELEROMETER: linear motion energy & walking sway (0..1)
 * - PROXIMITY: intimate near-field detection (close to face/pillow)
 * - LIGHT: optional ambient light level for subtle brightness/intensity adaptation
 */
class SpatialOrientationTracker(context: Context) : SensorEventListener {

    private val sensorManager = context.applicationContext
        .getSystemService(Context.SENSOR_SERVICE) as? SensorManager

    private val rotationSensor: Sensor? = sensorManager?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
    private val accelSensor: Sensor? = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private val proximitySensor: Sensor? = sensorManager?.getDefaultSensor(Sensor.TYPE_PROXIMITY)
    private val lightSensor: Sensor? = sensorManager?.getDefaultSensor(Sensor.TYPE_LIGHT)

    private val rotationMatrix = FloatArray(9)
    private val orientationAngles = FloatArray(3)
    private var rawSmoothedHeading = 0f
    private var frontOffsetDeg = 0f
    private var smoothedPitch = 0f
    private var hasInitialHeading = false

    private val gravity = FloatArray(3)
    private var smoothedMotion = 0f

    private val _headingDeg = MutableStateFlow(0f)
    val headingDeg: StateFlow<Float> = _headingDeg.asStateFlow()

    private val _pitchDeg = MutableStateFlow(0f)
    val pitchDeg: StateFlow<Float> = _pitchDeg.asStateFlow()

    private val _motionEnergy = MutableStateFlow(0f)
    val motionEnergy: StateFlow<Float> = _motionEnergy.asStateFlow()

    private val _isNearField = MutableStateFlow(false)
    val isNearField: StateFlow<Boolean> = _isNearField.asStateFlow()

    private val _ambientLightLux = MutableStateFlow(120f)
    val ambientLightLux: StateFlow<Float> = _ambientLightLux.asStateFlow()

    private val _ambientLightNorm = MutableStateFlow(0.55f)
    val ambientLightNorm: StateFlow<Float> = _ambientLightNorm.asStateFlow()

    private val _suggestedPosture = MutableStateFlow(BodyPosture.RECLINING)
    val suggestedPosture: StateFlow<BodyPosture> = _suggestedPosture.asStateFlow()

    val isSensorAvailable: Boolean
        get() = rotationSensor != null || accelSensor != null

    val hasProximitySensor: Boolean
        get() = proximitySensor != null

    val hasLightSensor: Boolean
        get() = lightSensor != null

    fun calibrateFrontHere() {
        frontOffsetDeg = rawSmoothedHeading
        _headingDeg.value = 0f
    }

    fun start() {
        rotationSensor?.let {
            sensorManager?.registerListener(this, it, SensorManager.SENSOR_DELAY_GAME)
        }
        accelSensor?.let {
            sensorManager?.registerListener(this, it, SensorManager.SENSOR_DELAY_UI)
        }
        proximitySensor?.let {
            sensorManager?.registerListener(this, it, SensorManager.SENSOR_DELAY_NORMAL)
        }
        lightSensor?.let {
            sensorManager?.registerListener(this, it, SensorManager.SENSOR_DELAY_NORMAL)
        }
    }

    fun stop() {
        sensorManager?.unregisterListener(this)
        hasInitialHeading = false
        _isNearField.value = false
    }

    override fun onSensorChanged(event: SensorEvent?) {
        val sensorEvent = event ?: return
        when (sensorEvent.sensor.type) {
            Sensor.TYPE_ROTATION_VECTOR -> {
                SensorManager.getRotationMatrixFromVector(rotationMatrix, sensorEvent.values)
                SensorManager.getOrientation(rotationMatrix, orientationAngles)
                val rawAzimuth = ((Math.toDegrees(orientationAngles[0].toDouble()).toFloat() + 360f) % 360f)
                val rawPitch = Math.toDegrees(orientationAngles[1].toDouble()).toFloat()

                if (!hasInitialHeading) {
                    rawSmoothedHeading = rawAzimuth
                    smoothedPitch = rawPitch
                    hasInitialHeading = true
                } else {
                    var delta = rawAzimuth - rawSmoothedHeading
                    while (delta > 180f) delta -= 360f
                    while (delta < -180f) delta += 360f
                    rawSmoothedHeading = (rawSmoothedHeading + delta * 0.18f + 360f) % 360f
                    smoothedPitch += (rawPitch - smoothedPitch) * 0.15f
                }

                _headingDeg.value = ((rawSmoothedHeading - frontOffsetDeg) % 360f + 360f) % 360f
                _pitchDeg.value = smoothedPitch
                updateSuggestedPosture()
            }

            Sensor.TYPE_ACCELEROMETER -> {
                val alpha = 0.82f
                gravity[0] = alpha * gravity[0] + (1 - alpha) * sensorEvent.values[0]
                gravity[1] = alpha * gravity[1] + (1 - alpha) * sensorEvent.values[1]
                gravity[2] = alpha * gravity[2] + (1 - alpha) * sensorEvent.values[2]

                val lx = sensorEvent.values[0] - gravity[0]
                val ly = sensorEvent.values[1] - gravity[1]
                val lz = sensorEvent.values[2] - gravity[2]
                val mag = sqrt(lx * lx + ly * ly + lz * lz)
                val normalized = (mag / 4.5f).coerceIn(0f, 1f)
                smoothedMotion += (normalized - smoothedMotion) * 0.18f
                _motionEnergy.value = smoothedMotion
                updateSuggestedPosture()
            }

            Sensor.TYPE_PROXIMITY -> {
                val maxRange = sensorEvent.sensor.maximumRange.coerceAtLeast(1f)
                val distance = sensorEvent.values.firstOrNull() ?: maxRange
                _isNearField.value = distance < maxRange * 0.6f && distance < 5f
            }

            Sensor.TYPE_LIGHT -> {
                val lux = sensorEvent.values.firstOrNull()?.coerceAtLeast(0f) ?: 120f
                _ambientLightLux.value = lux
                // Log scale maps 0 lux -> 0.0, ~100 lux -> 0.55, ~1000+ lux -> 0.90..1.0
                val norm = (log10(lux + 1f) / 3.2f).coerceIn(0f, 1f)
                _ambientLightNorm.value += (norm - _ambientLightNorm.value) * 0.2f
            }
        }
    }

    private fun updateSuggestedPosture() {
        val absPitch = abs(smoothedPitch)
        val motion = smoothedMotion
        val next = when {
            motion > 0.24f -> BodyPosture.WALKING
            absPitch < 22f -> BodyPosture.LYING_DOWN
            else -> BodyPosture.RECLINING
        }
        if (_suggestedPosture.value != next) {
            _suggestedPosture.value = next
        }
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
}
