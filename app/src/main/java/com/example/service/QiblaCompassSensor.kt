package com.example.service

import android.content.Context
import android.hardware.GeomagneticField
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.abs

data class CompassReading(
    val azimuthTrueNorth: Float = 0f,
    val accuracy: Int = SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM,
    val hasSensor: Boolean = true,
    val isReceivingLiveData: Boolean = false
) {
    val needsCalibration: Boolean
        get() = hasSensor && (accuracy == SensorManager.SENSOR_STATUS_UNRELIABLE || accuracy == SensorManager.SENSOR_STATUS_ACCURACY_LOW)
}

object CompassMath {
    /**
     * Computes a continuous target angle relative to [previousTarget] by taking the shortest
     * angular path (-180..+180) so animations never spin 360 degrees backwards across North.
     */
    fun unwrapShortestAngle(previousTarget: Float, nextWrappedDegrees: Float): Float {
        var delta = ((nextWrappedDegrees - previousTarget) % 360f + 540f) % 360f - 180f
        if (delta == -180f && nextWrappedDegrees > previousTarget) {
            delta = 180f
        }
        return previousTarget + delta
    }
}

class QiblaCompassSensor(context: Context) : SensorEventListener {

    private val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val rotationVectorSensor: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
    private val accelerometer: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
    private val magnetometer: Sensor? = sensorManager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)

    private val _reading = MutableStateFlow(
        CompassReading(
            hasSensor = (rotationVectorSensor != null || (accelerometer != null && magnetometer != null))
        )
    )
    val reading: StateFlow<CompassReading> = _reading.asStateFlow()

    private var latitude = 26.6476
    private var longitude = 74.0338
    private var cachedDeclination = computeDeclination(latitude, longitude)

    // Pre-allocated scratch arrays to prevent GC allocations on 50-60Hz sensor events
    private val gravity = FloatArray(3)
    private val geomagnetic = FloatArray(3)
    private val rotationMatrix = FloatArray(9)
    private val inclinationMatrix = FloatArray(9)
    private val orientationAngles = FloatArray(3)

    private var hasGravity = false
    private var hasMagnetic = false
    private var smoothedAzimuth: Float? = null
    private var currentAccuracy = SensorManager.SENSOR_STATUS_ACCURACY_MEDIUM

    fun updateCoordinates(lat: Double, lng: Double) {
        if (latitude != lat || longitude != lng) {
            latitude = lat
            longitude = lng
            cachedDeclination = computeDeclination(lat, lng)
        }
    }

    private fun computeDeclination(lat: Double, lng: Double): Float {
        return try {
            GeomagneticField(
                lat.toFloat(),
                lng.toFloat(),
                0f,
                System.currentTimeMillis()
            ).declination
        } catch (_: Exception) {
            0f
        }
    }

    fun start() {
        val hasRotation = rotationVectorSensor != null
        val hasAccelMag = accelerometer != null && magnetometer != null
        if (!hasRotation && !hasAccelMag) {
            _reading.value = CompassReading(hasSensor = false, isReceivingLiveData = false)
            return
        }

        if (rotationVectorSensor != null) {
            sensorManager.registerListener(this, rotationVectorSensor, SensorManager.SENSOR_DELAY_UI)
        }
        if (accelerometer != null && magnetometer != null) {
            sensorManager.registerListener(this, magnetometer, SensorManager.SENSOR_DELAY_UI)
            if (rotationVectorSensor == null) {
                sensorManager.registerListener(this, accelerometer, SensorManager.SENSOR_DELAY_UI)
            }
        }
    }

    fun stop() {
        sensorManager.unregisterListener(this)
    }

    override fun onSensorChanged(event: SensorEvent) {
        when (event.sensor.type) {
            Sensor.TYPE_ROTATION_VECTOR -> {
                SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
                SensorManager.getOrientation(rotationMatrix, orientationAngles)
                val magneticAzimuth = ((Math.toDegrees(orientationAngles[0].toDouble()).toFloat()) + 360f) % 360f
                publishAzimuth(magneticAzimuth)
            }
            Sensor.TYPE_ACCELEROMETER -> {
                val alpha = 0.15f
                if (!hasGravity) {
                    System.arraycopy(event.values, 0, gravity, 0, 3)
                    hasGravity = true
                } else {
                    for (i in 0..2) gravity[i] += alpha * (event.values[i] - gravity[i])
                }
                if (hasGravity && hasMagnetic && rotationVectorSensor == null) {
                    computeFallbackOrientation()
                }
            }
            Sensor.TYPE_MAGNETIC_FIELD -> {
                val alpha = 0.15f
                if (!hasMagnetic) {
                    System.arraycopy(event.values, 0, geomagnetic, 0, 3)
                    hasMagnetic = true
                } else {
                    for (i in 0..2) geomagnetic[i] += alpha * (event.values[i] - geomagnetic[i])
                }
                if (hasGravity && hasMagnetic && rotationVectorSensor == null) {
                    computeFallbackOrientation()
                }
            }
        }
    }

    private fun computeFallbackOrientation() {
        if (SensorManager.getRotationMatrix(rotationMatrix, inclinationMatrix, gravity, geomagnetic)) {
            SensorManager.getOrientation(rotationMatrix, orientationAngles)
            val magneticAzimuth = ((Math.toDegrees(orientationAngles[0].toDouble()).toFloat()) + 360f) % 360f
            publishAzimuth(magneticAzimuth)
        }
    }

    private fun publishAzimuth(magneticAzimuth: Float) {
        val trueAzimuth = ((magneticAzimuth + cachedDeclination) % 360f + 360f) % 360f
        val prev = smoothedAzimuth
        val next = if (prev == null) {
            trueAzimuth
        } else {
            var delta = trueAzimuth - prev
            if (delta > 180f) delta -= 360f
            if (delta < -180f) delta += 360f
            if (abs(delta) < 0.25f) prev else ((prev + 0.22f * delta) % 360f + 360f) % 360f
        }
        if (prev != null && abs(next - prev) < 0.05f && _reading.value.isReceivingLiveData) {
            return
        }
        smoothedAzimuth = next
        _reading.value = CompassReading(
            azimuthTrueNorth = next,
            accuracy = currentAccuracy,
            hasSensor = true,
            isReceivingLiveData = true
        )
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {
        if (sensor?.type == Sensor.TYPE_MAGNETIC_FIELD || sensor?.type == Sensor.TYPE_ROTATION_VECTOR) {
            currentAccuracy = accuracy
            _reading.value = _reading.value.copy(accuracy = accuracy)
        }
    }
}
