package com.sayalighate.camera.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PresetsTest {
    private val caps =
        CameraCaps(
            zoomMin = 1f,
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
            whiteBalances = WhiteBalance.entries,
            extensions = setOf(Extension.HDR, Extension.NIGHT, Extension.PORTRAIT),
        )

    private fun photo() = CameraSettings(mode = CaptureMode.PHOTO)

    private fun pro() = CameraSettings(mode = CaptureMode.PRO)

    @Test
    fun autoResetsEverything() {
        val dirty = pro().copy(evIndex = 3, whiteBalance = WhiteBalance.SHADE, manualExposure = true, zoomRatio = 4f)
        val s = Presets.apply(PresetId.AUTO, dirty, caps)
        assertEquals(0, s.evIndex)
        assertEquals(WhiteBalance.AUTO, s.whiteBalance)
        assertFalse(s.manualExposure)
        assertEquals(1f, s.zoomRatio, 0f)
    }

    @Test
    fun portraitUsesBokehExtensionAndZoom() {
        val s = Presets.apply(PresetId.PORTRAIT, photo(), caps)
        assertEquals(Extension.PORTRAIT, s.extension)
        assertEquals(2f, s.zoomRatio, 0f)
    }

    @Test
    fun nightUsesExtensionInPhotoMode() {
        val s = Presets.apply(PresetId.NIGHT, photo(), caps)
        assertEquals(Extension.NIGHT, s.extension)
        assertTrue(s.evIndex > 0)
    }

    @Test
    fun nightUsesManualExposureInProMode() {
        val s = Presets.apply(PresetId.NIGHT, pro(), caps)
        assertTrue(s.manualExposure)
        assertEquals(1600, s.iso)
        assertEquals(125_000_000L, s.shutterNs)
        assertEquals(Extension.NONE, s.extension)
    }

    @Test
    fun sportUsesFastShutter() {
        val s = Presets.apply(PresetId.SPORT, pro(), caps)
        assertEquals(800, s.iso)
        assertEquals(1_000_000L, s.shutterNs)
    }

    @Test
    fun astroClampsShutterAndFocusesAtInfinity() {
        val s = Presets.apply(PresetId.ASTRO, pro(), caps)
        assertEquals(3200, s.iso)
        assertEquals(2_000_000_000L, s.shutterNs)
        assertTrue(s.manualFocus)
        assertEquals(0f, s.focusDiopters, 0f)
    }

    @Test
    fun presetsDegradeGracefullyWithoutHardwareSupport() {
        val bare = CameraCaps()
        val s = Presets.apply(PresetId.NIGHT, photo(), bare)
        assertEquals(Extension.NONE, s.extension)
        assertEquals(0, s.evIndex)
        assertFalse(Presets.apply(PresetId.SPORT, pro(), bare).manualExposure)
    }

    @Test
    fun sunsetWarmsWhiteBalanceWhenSupported() {
        assertEquals(WhiteBalance.CLOUDY, Presets.apply(PresetId.SUNSET, photo(), caps).whiteBalance)
        assertEquals(WhiteBalance.AUTO, Presets.apply(PresetId.SUNSET, photo(), CameraCaps()).whiteBalance)
    }

    @Test
    fun videoModeHasNoPresets() {
        assertTrue(Presets.forMode(CaptureMode.VIDEO).isEmpty())
        assertTrue(PresetId.PORTRAIT in Presets.forMode(CaptureMode.PHOTO))
        assertTrue(PresetId.ASTRO in Presets.forMode(CaptureMode.PRO))
    }

    @Test
    fun autoPresetRestoresAutoEnhanceAndClearsLocks() {
        val withAuto = caps.copy(extensions = setOf(Extension.AUTO, Extension.HDR))
        val dirty =
            photo().copy(
                extension = Extension.NONE,
                colorMode = ColorMode.MONO,
                aeLock = true,
                focusLock = true,
            )
        val s = Presets.apply(PresetId.AUTO, dirty, withAuto.copy(colorModes = ColorMode.entries, aeLock = true))
        assertEquals(Extension.AUTO, s.extension)
        assertEquals(ColorMode.STANDARD, s.colorMode)
        assertFalse(s.anyLock)
    }
}
