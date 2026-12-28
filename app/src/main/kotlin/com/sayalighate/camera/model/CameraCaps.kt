package com.sayalighate.camera.model

import kotlin.math.roundToInt

/** What the bound camera can do. Defaults describe a camera that supports nothing special. */
data class CameraCaps(
    val zoomMin: Float = 1f,
    val zoomMax: Float = 1f,
    val evMin: Int = 0,
    val evMax: Int = 0,
    val evStep: Float = 0f,
    val isoMin: Int = 100,
    val isoMax: Int = 100,
    val shutterMinNs: Long = 125_000L,
    val shutterMaxNs: Long = 1_000_000_000L,
    val minFocusDiopters: Float = 0f,
    val manualSensor: Boolean = false,
    val hasFlash: Boolean = false,
    val whiteBalances: List<WhiteBalance> = listOf(WhiteBalance.AUTO),
    val extensions: Set<Extension> = emptySet(),
    val ultraHdr: Boolean = false,
) {
    val canManualFocus: Boolean get() = minFocusDiopters > 0f

    /** Exposure compensation index closest to [ev] stops, or 0 when the camera has no EV control. */
    fun evIndexFor(ev: Float): Int = if (evStep <= 0f) 0 else (ev / evStep).roundToInt()
}
