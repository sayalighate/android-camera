package com.sayalighate.camera.model

import kotlin.math.roundToInt

/** Which high-quality image processing modes the camera offers for still capture. */
data class HqSupport(
    val noiseReduction: Boolean = false,
    val edge: Boolean = false,
    val hotPixel: Boolean = false,
    val aberration: Boolean = false,
    val tonemap: Boolean = false,
    val shading: Boolean = false,
)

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
    val aeLock: Boolean = false,
    val awbLock: Boolean = false,
    val whiteBalances: List<WhiteBalance> = listOf(WhiteBalance.AUTO),
    val colorModes: List<ColorMode> = listOf(ColorMode.STANDARD),
    val extensions: Set<Extension> = emptySet(),
    val outputFormats: Set<PhotoFormat> = setOf(PhotoFormat.JPEG),
    val hq: HqSupport = HqSupport(),
    val hardwareLevel: String = "unknown",
    val sensorWidth: Int = 0,
    val sensorHeight: Int = 0,
) {
    val canManualFocus: Boolean get() = minFocusDiopters > 0f

    /** Exposure compensation index closest to [ev] stops, or 0 when the camera has no EV control. */
    fun evIndexFor(ev: Float): Int = if (evStep <= 0f) 0 else (ev / evStep).roundToInt()
}
