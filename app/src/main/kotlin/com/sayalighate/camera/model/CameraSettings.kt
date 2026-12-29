package com.sayalighate.camera.model

import android.hardware.camera2.CameraMetadata

enum class CaptureMode { VIDEO, PHOTO, PRO }

enum class Lens { BACK, FRONT }

enum class FlashSetting {
    OFF,
    AUTO,
    ON,
    ;

    fun next(): FlashSetting = entries[(ordinal + 1) % entries.size]
}

enum class TimerSetting(
    val seconds: Int,
) {
    OFF(0),
    THREE(3),
    TEN(10),
    ;

    fun next(): TimerSetting = entries[(ordinal + 1) % entries.size]
}

enum class GridType { OFF, THIRDS, GOLDEN }

enum class AspectSetting { RATIO_4_3, RATIO_16_9 }

enum class VideoQuality { AUTO, HD, FHD, UHD }

/** Vendor image processing (CameraX Extensions). AUTO lets the phone pick HDR or Night per scene. */
enum class Extension { NONE, AUTO, HDR, NIGHT, PORTRAIT }

/** Colour look. STANDARD is untouched. Others are offered only when the camera supports them. */
enum class ColorMode { STANDARD, PUNCH, MONO, SEPIA, NEGATIVE }

/** Output file type for photos. RAW needs CameraX 1.5 and camera support. */
enum class PhotoFormat(
    val isRaw: Boolean,
) {
    JPEG(false),
    ULTRA_HDR(false),
    RAW_JPEG(true),
    RAW(true),
}

enum class VolumeKeyAction { SHUTTER, ZOOM, OFF }

/** Top-level gallery folder. Videos use the matching video directory. */
enum class SaveRoot(
    val photoDir: String,
    val videoDir: String,
) {
    DCIM("DCIM", "DCIM"),
    PICTURES("Pictures", "Movies"),
}

/** Values map to Camera2 CONTROL_AWB_MODE_*. */
enum class WhiteBalance(
    val mode: Int,
) {
    AUTO(CameraMetadata.CONTROL_AWB_MODE_AUTO),
    INCANDESCENT(CameraMetadata.CONTROL_AWB_MODE_INCANDESCENT),
    FLUORESCENT(CameraMetadata.CONTROL_AWB_MODE_FLUORESCENT),
    WARM_FLUORESCENT(CameraMetadata.CONTROL_AWB_MODE_WARM_FLUORESCENT),
    DAYLIGHT(CameraMetadata.CONTROL_AWB_MODE_DAYLIGHT),
    CLOUDY(CameraMetadata.CONTROL_AWB_MODE_CLOUDY_DAYLIGHT),
    TWILIGHT(CameraMetadata.CONTROL_AWB_MODE_TWILIGHT),
    SHADE(CameraMetadata.CONTROL_AWB_MODE_SHADE),
}

/** Settings that describe how the camera is driven. Always pass through [coerce] before applying. */
data class CameraSettings(
    val mode: CaptureMode = CaptureMode.PHOTO,
    val lens: Lens = Lens.BACK,
    val flash: FlashSetting = FlashSetting.OFF,
    val timer: TimerSetting = TimerSetting.OFF,
    val zoomRatio: Float = 1f,
    val evIndex: Int = 0,
    val extension: Extension = Extension.AUTO,
    val whiteBalance: WhiteBalance = WhiteBalance.AUTO,
    val colorMode: ColorMode = ColorMode.STANDARD,
    val aeLock: Boolean = false,
    val awbLock: Boolean = false,
    val focusLock: Boolean = false,
    val manualExposure: Boolean = false,
    val iso: Int = DEFAULT_ISO,
    val shutterNs: Long = DEFAULT_SHUTTER_NS,
    val manualFocus: Boolean = false,
    val focusDiopters: Float = 0f,
) {
    val anyLock: Boolean get() = aeLock || awbLock || focusLock

    /** Clamps every value to what the current camera supports and drops modes that are not available. */
    fun coerce(caps: CameraCaps): CameraSettings =
        copy(
            zoomRatio = zoomRatio.coerceIn(caps.zoomMin, caps.zoomMax),
            evIndex = evIndex.coerceIn(caps.evMin, caps.evMax),
            extension = resolveExtension(caps),
            whiteBalance = if (whiteBalance in caps.whiteBalances) whiteBalance else WhiteBalance.AUTO,
            colorMode = if (colorMode in caps.colorModes) colorMode else ColorMode.STANDARD,
            aeLock = aeLock && caps.aeLock,
            awbLock = awbLock && caps.awbLock,
            manualExposure = manualExposure && mode == CaptureMode.PRO && caps.manualSensor,
            iso = iso.coerceIn(caps.isoMin, caps.isoMax),
            shutterNs = shutterNs.coerceIn(caps.shutterMinNs, caps.shutterMaxNs),
            manualFocus = manualFocus && mode == CaptureMode.PRO && caps.canManualFocus,
            focusDiopters = focusDiopters.coerceIn(0f, caps.minFocusDiopters),
            flash = if (caps.hasFlash) flash else FlashSetting.OFF,
        )

    /** Extensions only apply to photos. AUTO falls back to HDR, then to no processing. */
    private fun resolveExtension(caps: CameraCaps): Extension =
        when {
            mode != CaptureMode.PHOTO -> Extension.NONE
            extension in caps.extensions -> extension
            extension == Extension.AUTO && Extension.HDR in caps.extensions -> Extension.HDR
            else -> Extension.NONE
        }

    companion object {
        const val DEFAULT_ISO = 100
        const val DEFAULT_SHUTTER_NS = 16_666_667L
    }
}

/** Preferences that survive restarts. */
data class AppPrefs(
    val photoFormat: PhotoFormat = PhotoFormat.JPEG,
    val maxResolution: Boolean = false,
    val aspect: AspectSetting = AspectSetting.RATIO_4_3,
    val videoQuality: VideoQuality = VideoQuality.AUTO,
    val grid: GridType = GridType.THIRDS,
    val levelEnabled: Boolean = true,
    val volumeKey: VolumeKeyAction = VolumeKeyAction.SHUTTER,
    val burstOnHold: Boolean = true,
    val shutterSound: Boolean = true,
    val mirrorFront: Boolean = true,
    val saveRoot: SaveRoot = SaveRoot.DCIM,
    val saveFolder: String = SavePath.DEFAULT_FOLDER,
)
