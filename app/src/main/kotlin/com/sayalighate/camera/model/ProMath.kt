package com.sayalighate.camera.model

import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.roundToLong

/** Formatting and stop tables for the manual controls. */
object ProMath {
    private const val NS_PER_SECOND = 1_000_000_000L
    private val SHUTTER_DENOMINATORS = listOf(8000, 4000, 2000, 1000, 500, 250, 125, 60, 30, 15, 8, 4, 2)
    private val SHUTTER_SECONDS = listOf(1, 2, 4, 8, 15, 30)
    private val ISO_STOPS = listOf(50, 100, 200, 400, 800, 1600, 3200, 6400, 12800)
    private val ZOOM_STOPS = listOf(1f, 2f, 3f, 5f, 10f)
    private const val ZOOM_EPSILON = 0.05f
    private const val ZOOM_ROUNDING = 10f
    private const val FOCUS_INFINITY_LIMIT = 0.01f
    private const val CM_PER_METER = 100f

    /** Whole-stop shutter times that fit the range, always containing at least one value. */
    fun shutterStops(
        minNs: Long,
        maxNs: Long,
    ): List<Long> {
        val all =
            SHUTTER_DENOMINATORS.map { NS_PER_SECOND / it } + SHUTTER_SECONDS.map { it * NS_PER_SECOND }
        val inRange = all.filter { it in minNs..maxNs }
        return inRange.ifEmpty { listOf(minNs.coerceAtMost(maxNs)) }
    }

    fun nearestIndex(
        stops: List<Long>,
        valueNs: Long,
    ): Int = stops.indices.minByOrNull { abs(stops[it] - valueNs) } ?: 0

    fun shutterLabel(ns: Long): String =
        if (ns < NS_PER_SECOND) {
            "1/${(NS_PER_SECOND.toDouble() / ns).roundToLong()}"
        } else {
            val seconds = ns.toDouble() / NS_PER_SECOND
            if (seconds == seconds.toLong().toDouble()) "${seconds.toLong()}s" else format("%.1fs", seconds)
        }

    fun isoStops(
        min: Int,
        max: Int,
    ): List<Int> = (ISO_STOPS.filter { it in min..max } + min + max).distinct().sorted()

    fun nearestIso(
        stops: List<Int>,
        iso: Int,
    ): Int = stops.indices.minByOrNull { abs(stops[it] - iso) } ?: 0

    fun evLabel(
        index: Int,
        step: Float,
    ): String = if (index == 0) "0.0" else format("%+.1f", index * step)

    fun focusLabel(diopters: Float): String =
        if (diopters <= FOCUS_INFINITY_LIMIT) {
            "\u221E"
        } else {
            "${(CM_PER_METER / diopters).roundToInt()} cm"
        }

    /** Quick zoom buttons. Includes the ultra-wide minimum when the camera zooms out below 1x. */
    fun zoomStops(
        min: Float,
        max: Float,
    ): List<Float> {
        val wide =
            if (min <
                1f - ZOOM_EPSILON
            ) {
                listOf((min * ZOOM_ROUNDING).roundToInt() / ZOOM_ROUNDING)
            } else {
                emptyList()
            }
        return wide + ZOOM_STOPS.filter { it <= max + ZOOM_EPSILON }
    }

    fun zoomLabel(zoom: Float): String =
        if (abs(zoom - zoom.roundToInt()) < ZOOM_EPSILON) "${zoom.roundToInt()}x" else format("%.1fx", zoom)

    private fun format(
        pattern: String,
        value: Number,
    ): String = String.format(Locale.US, pattern, value)
}
