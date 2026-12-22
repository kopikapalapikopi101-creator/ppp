package com.example.model

import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sign

/** Pure math helpers for analog stick dead zones, response curves, triggers, and mouse accel. */
object InputMath {

    fun processStick(
        rawX: Float,
        rawY: Float,
        deadZone: Float,
        sensitivity: Float,
        curve: ResponseCurve,
        invertX: Boolean,
        invertY: Boolean
    ): Pair<Float, Float> {
        val dz = deadZone.coerceIn(0f, 0.45f)
        val mag = hypot(rawX.toDouble(), rawY.toDouble()).toFloat()
        if (mag <= dz || mag == 0f) return 0f to 0f

        val clampedMag = mag.coerceAtMost(1f)
        val rescaled = ((clampedMag - dz) / (1f - dz)).coerceIn(0f, 1f)
        val curved = applyCurve(rescaled, curve)
        val scaledMag = (curved * sensitivity.coerceIn(0.2f, 2.5f)).coerceIn(0f, 1f)

        val nx = (rawX / mag) * scaledMag
        val ny = (rawY / mag) * scaledMag
        val outX = if (invertX) -nx else nx
        val outY = if (invertY) -ny else ny
        return outX.coerceIn(-1f, 1f) to outY.coerceIn(-1f, 1f)
    }

    fun applyCurve(normalizedMagnitude: Float, curve: ResponseCurve): Float {
        val m = normalizedMagnitude.coerceIn(0f, 1f)
        return when (curve) {
            ResponseCurve.LINEAR -> m
            ResponseCurve.PRECISION -> m.pow(1.65f)
            ResponseCurve.AGGRESSIVE -> m.pow(0.68f)
        }.coerceIn(0f, 1f)
    }

    fun processTrigger(
        rawValue: Float,
        deadZone: Float,
        sensitivity: Float
    ): Float {
        val dz = deadZone.coerceIn(0f, 0.4f)
        val clamped = rawValue.coerceIn(0f, 1f)
        if (clamped <= dz) return 0f
        val rescaled = ((clamped - dz) / (1f - dz)).coerceIn(0f, 1f)
        return (rescaled * sensitivity.coerceIn(0.2f, 2.5f)).coerceIn(0f, 1f)
    }

    fun axisToInt16(value: Float): Short {
        return (value.coerceIn(-1f, 1f) * Short.MAX_VALUE).roundToInt()
            .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            .toShort()
    }

    fun triggerToUint8(value: Float): Int {
        return (value.coerceIn(0f, 1f) * 255f).roundToInt().coerceIn(0, 255)
    }

    fun processMouseDelta(
        rawDelta: Float,
        sensitivity: Float,
        acceleration: Float
    ): Short {
        val mag = abs(rawDelta)
        if (mag < 0.05f) return 0
        val accelFactor = 1f + ((mag / 18f).coerceAtMost(2.5f) * (acceleration.coerceIn(1f, 2.5f) - 1f))
        val scaled = rawDelta * sensitivity.coerceIn(0.2f, 3.0f) * accelFactor
        return (sign(rawDelta) * abs(scaled)).roundToInt()
            .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            .toShort()
    }
}
