package com.sayalighate.camera.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class CameraSettingsTest {
    private val caps =
        CameraCaps(
            zoomMin = 0.6f,
            zoomMax = 8f,
            evMin = -6,
            evMax = 6,
            evStep = 0.33f,
            isoMin = 50,
            isoMax = 3200,
            shutterMinNs = 100_000L,
            shutterMaxNs = 2_000_000_000L,
            minFocusDiopters = 10f,
            manualSensor = true,
            hasFlash = true,
            whiteBalances = listOf(WhiteBalance.AUTO, WhiteBalance.DAYLIGHT),
            extensions = setOf(Extension.HDR),
        )

    @Test
    fun coerceClampsNumbersToCameraLimits() {
        val s =
            CameraSettings(mode = CaptureMode.PRO, zoomRatio = 20f, evIndex = 99, iso = 10, shutterNs = 9_000_000_000L)
        val c = s.coerce(caps)
        assertEquals(8f, c.zoomRatio, 0f)
        assertEquals(6, c.evIndex)
        assertEquals(50, c.iso)
        assertEquals(2_000_000_000L, c.shutterNs)
    }

    @Test
    fun coerceDropsManualControlsOutsideProMode() {
        val s = CameraSettings(mode = CaptureMode.PHOTO, manualExposure = true, manualFocus = true)
        val c = s.coerce(caps)
        assertFalse(c.manualExposure)
        assertFalse(c.manualFocus)
    }

    @Test
    fun coerceDropsManualControlsWithoutSensorSupport() {
        val s = CameraSettings(mode = CaptureMode.PRO, manualExposure = true, manualFocus = true)
        val c = s.coerce(caps.copy(manualSensor = false, minFocusDiopters = 0f))
        assertFalse(c.manualExposure)
        assertFalse(c.manualFocus)
    }

    @Test
    fun coerceKeepsExtensionOnlyInPhotoModeWhenSupported() {
        assertEquals(
            Extension.HDR,
            CameraSettings(mode = CaptureMode.PHOTO, extension = Extension.HDR).coerce(caps).extension,
        )
        assertEquals(
            Extension.NONE,
            CameraSettings(mode = CaptureMode.PRO, extension = Extension.HDR).coerce(caps).extension,
        )
        assertEquals(
            Extension.NONE,
            CameraSettings(mode = CaptureMode.PHOTO, extension = Extension.NIGHT).coerce(caps).extension,
        )
    }

    @Test
    fun coerceFallsBackToAutoWhiteBalanceAndNoFlash() {
        val s = CameraSettings(whiteBalance = WhiteBalance.SHADE, flash = FlashSetting.ON)
        val c = s.coerce(caps.copy(hasFlash = false))
        assertEquals(WhiteBalance.AUTO, c.whiteBalance)
        assertEquals(FlashSetting.OFF, c.flash)
    }

    @Test
    fun flashAndTimerCycleThroughAllValues() {
        assertEquals(FlashSetting.AUTO, FlashSetting.OFF.next())
        assertEquals(FlashSetting.OFF, FlashSetting.ON.next())
        assertEquals(TimerSetting.THREE, TimerSetting.OFF.next())
        assertEquals(TimerSetting.OFF, TimerSetting.TEN.next())
    }
}
