package com.sayalighate.camera.model

import java.util.Locale

/** Plain-text summary of what a camera offers to apps. Meant to be copied into a bug report. */
object CameraReport {
    private const val MEGAPIXEL = 1_000_000.0

    fun text(
        caps: CameraCaps,
        lens: Lens,
        device: String,
    ): String =
        buildList {
            add("Device: $device")
            add("Camera: ${lens.name.lowercase(Locale.US)}, hardware level ${caps.hardwareLevel}")
            add("Sensor: ${sensor(caps)}")
            add("Zoom: ${zoom(caps)}")
            add("Manual exposure: ${manualExposure(caps)}")
            add(
                "Manual focus: ${if (caps.canManualFocus) {
                    "yes, closest ${ProMath.focusLabel(
                        caps.minFocusDiopters,
                    )}"
                } else {
                    "no"
                }}",
            )
            add("Exposure compensation: ${exposureComp(caps)}")
            add("Flash: ${yesNo(caps.hasFlash)}, AE lock: ${yesNo(caps.aeLock)}, AWB lock: ${yesNo(caps.awbLock)}")
            add("Extensions: ${names(caps.extensions.map { it.name })}")
            add("Photo formats: ${names(caps.outputFormats.map { it.name })}")
            add("Color modes: ${names(caps.colorModes.map { it.name })}")
            add("White balance: ${names(caps.whiteBalances.map { it.name })}")
            add("High-quality processing: ${names(highQuality(caps.hq))}")
        }.joinToString("\n")

    private fun sensor(caps: CameraCaps): String =
        if (caps.sensorWidth <= 0 || caps.sensorHeight <= 0) {
            "unknown"
        } else {
            val mp = caps.sensorWidth.toLong() * caps.sensorHeight / MEGAPIXEL
            "${caps.sensorWidth}x${caps.sensorHeight} (${String.format(Locale.US, "%.1f", mp)} MP)"
        }

    private fun zoom(caps: CameraCaps): String =
        "${ProMath.zoomLabel(caps.zoomMin)} to ${ProMath.zoomLabel(caps.zoomMax)}"

    private fun manualExposure(caps: CameraCaps): String =
        if (caps.manualSensor) {
            "yes, ISO ${caps.isoMin}-${caps.isoMax}, shutter " +
                "${ProMath.shutterLabel(caps.shutterMinNs)} to ${ProMath.shutterLabel(caps.shutterMaxNs)}"
        } else {
            "no"
        }

    private fun exposureComp(caps: CameraCaps): String =
        if (caps.evMin == caps.evMax) {
            "no"
        } else {
            "${ProMath.evLabel(caps.evMin, caps.evStep)} to ${ProMath.evLabel(caps.evMax, caps.evStep)} EV"
        }

    private fun highQuality(hq: HqSupport): List<String> =
        listOfNotNull(
            "noise reduction".takeIf { hq.noiseReduction },
            "edge".takeIf { hq.edge },
            "hot pixel".takeIf { hq.hotPixel },
            "aberration".takeIf { hq.aberration },
            "tone map".takeIf { hq.tonemap },
            "lens shading".takeIf { hq.shading },
        )

    private fun yesNo(value: Boolean) = if (value) "yes" else "no"

    private fun names(values: List<String>) = if (values.isEmpty()) "none" else values.sorted().joinToString(", ")
}
