package com.sayalighate.camera.model

import android.view.Surface
import kotlin.math.atan2

/** Pure helpers for device orientation and the level indicator. */
object Sensors {
    private const val FULL_CIRCLE = 360
    private const val QUARTER = 90
    private const val EIGHTH = 45

    /** Maps an OrientationEventListener angle to a Surface rotation, or null while unknown. */
    fun surfaceRotation(degrees: Int): Int? {
        if (degrees < 0) return null
        return when (((degrees + EIGHTH) % FULL_CIRCLE) / QUARTER) {
            0 -> Surface.ROTATION_0
            1 -> Surface.ROTATION_270
            2 -> Surface.ROTATION_180
            else -> Surface.ROTATION_90
        }
    }

    /** Roll of a portrait-held phone from gravity x/y. 0 means level, positive tilts right. */
    fun rollDegrees(
        gravityX: Float,
        gravityY: Float,
    ): Float = Math.toDegrees(atan2(gravityX, gravityY).toDouble()).toFloat()

    fun smooth(
        previous: Float,
        next: Float,
        alpha: Float,
    ): Float = previous + alpha * (next - previous)
}
