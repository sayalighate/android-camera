package com.sayalighate.camera.model

enum class PresetId { AUTO, PORTRAIT, LANDSCAPE, NIGHT, FOOD, SUNSET, SPORT, ASTRO }

/** One-tap scene setups. Unsupported parts are dropped by [CameraSettings.coerce]. */
object Presets {
    private const val NS_PER_SECOND = 1_000_000_000L
    private const val PORTRAIT_ZOOM = 2f
    private const val EV_BRIGHTER = 0.3f
    private const val EV_DARKER = -0.3f
    private const val EV_NIGHT = 0.7f
    private const val EV_SUNSET = -0.7f
    private const val NIGHT_ISO = 1600
    private const val NIGHT_DENOMINATOR = 8
    private const val SPORT_ISO = 800
    private const val SPORT_DENOMINATOR = 1000
    private const val ASTRO_ISO = 3200
    private const val ASTRO_SECONDS = 10L

    val photo =
        listOf(PresetId.AUTO, PresetId.PORTRAIT, PresetId.LANDSCAPE, PresetId.NIGHT, PresetId.FOOD, PresetId.SUNSET)
    val pro = listOf(PresetId.AUTO, PresetId.SPORT, PresetId.NIGHT, PresetId.ASTRO, PresetId.LANDSCAPE)

    fun forMode(mode: CaptureMode): List<PresetId> =
        when (mode) {
            CaptureMode.PHOTO -> photo
            CaptureMode.PRO -> pro
            CaptureMode.VIDEO -> emptyList()
        }

    fun apply(
        id: PresetId,
        current: CameraSettings,
        caps: CameraCaps,
    ): CameraSettings {
        val base =
            current.copy(
                extension = Extension.AUTO,
                evIndex = 0,
                whiteBalance = WhiteBalance.AUTO,
                colorMode = ColorMode.STANDARD,
                aeLock = false,
                awbLock = false,
                focusLock = false,
                manualExposure = false,
                manualFocus = false,
                zoomRatio = 1f,
            )
        val manual = current.mode == CaptureMode.PRO && caps.manualSensor
        return when (id) {
            PresetId.AUTO -> base
            PresetId.PORTRAIT ->
                base.copy(
                    extension = Extension.PORTRAIT,
                    evIndex = caps.evIndexFor(EV_BRIGHTER),
                    zoomRatio = PORTRAIT_ZOOM,
                )
            PresetId.LANDSCAPE -> base.copy(extension = Extension.HDR, evIndex = caps.evIndexFor(EV_DARKER))
            PresetId.NIGHT ->
                if (manual) {
                    base.manual(NIGHT_ISO, NS_PER_SECOND / NIGHT_DENOMINATOR)
                } else {
                    base.copy(extension = Extension.NIGHT, evIndex = caps.evIndexFor(EV_NIGHT))
                }
            PresetId.SPORT ->
                if (manual) {
                    base.manual(SPORT_ISO, NS_PER_SECOND / SPORT_DENOMINATOR)
                } else {
                    base.copy(evIndex = caps.evIndexFor(EV_DARKER))
                }
            PresetId.FOOD -> base.copy(evIndex = caps.evIndexFor(EV_BRIGHTER))
            PresetId.SUNSET -> base.copy(whiteBalance = WhiteBalance.CLOUDY, evIndex = caps.evIndexFor(EV_SUNSET))
            PresetId.ASTRO ->
                if (manual) {
                    base.manual(ASTRO_ISO, ASTRO_SECONDS * NS_PER_SECOND).copy(manualFocus = true, focusDiopters = 0f)
                } else {
                    base
                }
        }.coerce(caps)
    }

    private fun CameraSettings.manual(
        iso: Int,
        shutterNs: Long,
    ) = copy(manualExposure = true, iso = iso, shutterNs = shutterNs)
}
