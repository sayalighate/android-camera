package com.sayalighate.camera.model

import kotlin.math.pow

/** Tone curve for the PUNCH look. Camera2 contrast curves must include the sRGB transfer function. */
object ColorMath {
    const val CURVE_POINTS = 33
    private const val SRGB_LINEAR_LIMIT = 0.0031308f
    private const val SRGB_LINEAR_SLOPE = 12.92f
    private const val SRGB_SCALE = 1.055f
    private const val SRGB_OFFSET = 0.055f
    private const val SRGB_GAMMA = 2.4f
    private const val CONTRAST_STRENGTH = 0.35f
    private const val SMOOTHSTEP_A = 3f
    private const val SMOOTHSTEP_B = 2f

    fun srgbEncode(linear: Float): Float =
        if (linear <= SRGB_LINEAR_LIMIT) {
            linear * SRGB_LINEAR_SLOPE
        } else {
            SRGB_SCALE * linear.pow(1f / SRGB_GAMMA) - SRGB_OFFSET
        }

    /** Pushes values away from mid grey. Endpoints stay fixed. */
    fun contrast(value: Float): Float {
        val smooth = value * value * (SMOOTHSTEP_A - SMOOTHSTEP_B * value)
        return value + CONTRAST_STRENGTH * (smooth - value)
    }

    /** Interleaved (input, output) pairs from 0 to 1. */
    fun punchCurve(points: Int = CURVE_POINTS): FloatArray {
        require(points >= 2) { "A curve needs at least two points" }
        val curve = FloatArray(points * 2)
        for (i in 0 until points) {
            val x = i / (points - 1).toFloat()
            curve[i * 2] = x
            curve[i * 2 + 1] = contrast(srgbEncode(x)).coerceIn(0f, 1f)
        }
        return curve
    }
}
