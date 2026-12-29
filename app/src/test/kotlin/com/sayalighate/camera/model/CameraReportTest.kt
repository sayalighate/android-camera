package com.sayalighate.camera.model

import org.junit.Assert.assertTrue
import org.junit.Test

class CameraReportTest {
    private val device = "Test Phone, Android 14 (API 34)"

    @Test
    fun bareCameraReportsNoOptionalFeatures() {
        val text = CameraReport.text(CameraCaps(), Lens.BACK, device)
        assertTrue(text.contains("Device: $device"))
        assertTrue(text.contains("Manual exposure: no"))
        assertTrue(text.contains("Manual focus: no"))
        assertTrue(text.contains("Extensions: none"))
        assertTrue(text.contains("Photo formats: JPEG"))
        assertTrue(text.contains("High-quality processing: none"))
        assertTrue(text.contains("Sensor: unknown"))
    }

    @Test
    fun capableCameraReportsRangesAndFeatures() {
        val caps =
            CameraCaps(
                zoomMin = 0.6f,
                zoomMax = 8f,
                evMin = -6,
                evMax = 6,
                evStep = 0.5f,
                isoMin = 50,
                isoMax = 3200,
                shutterMinNs = 125_000L,
                shutterMaxNs = 1_000_000_000L,
                minFocusDiopters = 10f,
                manualSensor = true,
                extensions = setOf(Extension.NIGHT, Extension.HDR),
                outputFormats = setOf(PhotoFormat.JPEG, PhotoFormat.RAW),
                hq = HqSupport(noiseReduction = true, edge = true),
                hardwareLevel = "LIMITED",
                sensorWidth = 8160,
                sensorHeight = 6144,
            )
        val text = CameraReport.text(caps, Lens.FRONT, device)
        assertTrue(text.contains("front, hardware level LIMITED"))
        assertTrue(text.contains("Sensor: 8160x6144 (50.1 MP)"))
        assertTrue(text.contains("Zoom: 0.6x to 8x"))
        assertTrue(text.contains("ISO 50-3200, shutter 1/8000 to 1s"))
        assertTrue(text.contains("Exposure compensation: -3.0 to +3.0 EV"))
        assertTrue(text.contains("Extensions: HDR, NIGHT"))
        assertTrue(text.contains("Photo formats: JPEG, RAW"))
        assertTrue(text.contains("High-quality processing: noise reduction, edge"))
    }
}
