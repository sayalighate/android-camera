package com.sayalighate.camera.camera

import android.Manifest
import android.annotation.SuppressLint
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraMetadata
import android.hardware.camera2.CaptureRequest
import android.hardware.camera2.params.TonemapCurve
import android.media.MediaActionSound
import android.os.Build
import android.provider.MediaStore
import androidx.annotation.OptIn
import androidx.camera.camera2.interop.Camera2CameraControl
import androidx.camera.camera2.interop.Camera2CameraInfo
import androidx.camera.camera2.interop.Camera2Interop
import androidx.camera.camera2.interop.CaptureRequestOptions
import androidx.camera.camera2.interop.ExperimentalCamera2Interop
import androidx.camera.core.Camera
import androidx.camera.core.CameraInfo
import androidx.camera.core.CameraSelector
import androidx.camera.core.FocusMeteringAction
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.core.UseCase
import androidx.camera.core.resolutionselector.AspectRatioStrategy
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.extensions.ExtensionMode
import androidx.camera.extensions.ExtensionsManager
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.video.FallbackStrategy
import androidx.camera.video.MediaStoreOutputOptions
import androidx.camera.video.Quality
import androidx.camera.video.QualitySelector
import androidx.camera.video.Recorder
import androidx.camera.video.Recording
import androidx.camera.video.VideoCapture
import androidx.camera.video.VideoRecordEvent
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import com.sayalighate.camera.model.AppPrefs
import com.sayalighate.camera.model.AspectSetting
import com.sayalighate.camera.model.CameraCaps
import com.sayalighate.camera.model.CameraSettings
import com.sayalighate.camera.model.CaptureMode
import com.sayalighate.camera.model.ColorMath
import com.sayalighate.camera.model.ColorMode
import com.sayalighate.camera.model.Extension
import com.sayalighate.camera.model.FlashSetting
import com.sayalighate.camera.model.HqSupport
import com.sayalighate.camera.model.Lens
import com.sayalighate.camera.model.PhotoFormat
import com.sayalighate.camera.model.SavePath
import com.sayalighate.camera.model.VideoQuality
import com.sayalighate.camera.model.WhiteBalance
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max

/**
 * Owns the CameraX session. Call from the main thread only.
 * Manual controls go through Camera2 interop so they apply to preview and still capture without rebinding.
 * Still-image quality flags are attached to the ImageCapture use case only, so the preview stays smooth.
 */
@OptIn(ExperimentalCamera2Interop::class)
class CameraController(
    context: Context,
    private val onEvent: (CameraEvent) -> Unit,
) {
    private val appContext = context.applicationContext
    private val mainExecutor = ContextCompat.getMainExecutor(appContext)
    private val shutterSound by lazy { MediaActionSound().also { it.load(MediaActionSound.SHUTTER_CLICK) } }
    private var provider: ProcessCameraProvider? = null
    private var extensions: ExtensionsManager? = null
    private var previewView: PreviewView? = null
    private var camera: Camera? = null
    private var imageCapture: ImageCapture? = null
    private var videoCapture: VideoCapture<Recorder>? = null
    private var recording: Recording? = null
    private var frontFacing = false
    private var activeFormat = PhotoFormat.JPEG

    private val photoCallback =
        object : ImageCapture.OnImageSavedCallback {
            override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                output.savedUri?.let { onEvent(CameraEvent.PhotoSaved(it)) }
                    ?: onEvent(CameraEvent.Failed(CameraEvent.Reason.PHOTO))
            }

            override fun onError(exception: ImageCaptureException) {
                onEvent(CameraEvent.Failed(CameraEvent.Reason.PHOTO))
            }
        }

    private val punchCurve by lazy {
        val points = ColorMath.punchCurve()
        TonemapCurve(points, points, points)
    }

    /** Binds the use cases for [settings] and returns what the camera supports. */
    suspend fun bind(
        owner: LifecycleOwner,
        view: PreviewView,
        settings: CameraSettings,
        prefs: AppPrefs,
    ): CameraCaps {
        previewView = view
        val cameraProvider = provider ?: ProcessCameraProvider.getInstance(appContext).await(mainExecutor)
        provider = cameraProvider
        val extManager =
            extensions ?: ExtensionsManager.getInstanceAsync(appContext, cameraProvider).await(mainExecutor)
        extensions = extManager

        cameraProvider.unbindAll()
        stopRecording()
        val base = baseSelector(settings.lens)
        val baseInfo = base.filter(cameraProvider.availableCameraInfos).firstOrNull()
        if (baseInfo == null) {
            onEvent(CameraEvent.Failed(CameraEvent.Reason.CAMERA))
            return CameraCaps()
        }
        frontFacing = settings.lens == Lens.FRONT
        val info = Camera2CameraInfo.from(baseInfo)
        val supportedExtensions = supportedExtensions(extManager, base)
        val baseFormats = outputFormats(baseInfo)

        // RAW cannot be combined with vendor processing, so a RAW choice wins over the extension.
        val wantsRaw = prefs.photoFormat.isRaw && prefs.photoFormat in baseFormats
        val useExtension =
            settings.extension.takeIf { it in supportedExtensions && settings.mode == CaptureMode.PHOTO && !wantsRaw }
        val selector = useExtension?.let { extManager.getExtensionEnabledCameraSelector(base, it.toMode()) } ?: base
        val formats =
            if (useExtension ==
                null
            ) {
                baseFormats
            } else {
                outputFormats(cameraInfoOrNull(cameraProvider, selector))
            }
        activeFormat = prefs.photoFormat.takeIf { it in formats } ?: PhotoFormat.JPEG

        val cases = buildUseCases(view, settings, prefs, if (useExtension == null) readHq(info) else HqSupport())
        val bound =
            runCatching { bindAll(cameraProvider, owner, selector, cases) }
                .getOrElse {
                    onEvent(CameraEvent.Failed(CameraEvent.Reason.CAMERA))
                    return CameraCaps()
                }
        camera = bound
        return readCaps(bound, info, supportedExtensions, baseFormats)
    }

    fun detach() {
        stopRecording()
        provider?.unbindAll()
        camera = null
        imageCapture = null
        videoCapture = null
        previewView = null
    }

    /** Pushes zoom, exposure, flash, locks, colour and manual overrides to the running camera. */
    fun apply(
        settings: CameraSettings,
        caps: CameraCaps,
    ) {
        val cam = camera ?: return
        cam.cameraControl.setZoomRatio(settings.zoomRatio)
        cam.cameraControl.setExposureCompensationIndex(settings.evIndex)
        imageCapture?.flashMode = settings.flash.toImageCaptureMode()
        cam.cameraControl.enableTorch(settings.mode == CaptureMode.VIDEO && settings.flash == FlashSetting.ON)
        runCatching {
            Camera2CameraControl.from(cam.cameraControl).setCaptureRequestOptions(requestOptions(settings, caps))
        }
    }

    fun setTargetRotation(rotation: Int) {
        imageCapture?.targetRotation = rotation
        videoCapture?.targetRotation = rotation
    }

    /** Focuses at a point. With [lock] the focus stays put instead of returning to continuous autofocus. */
    fun focusAt(
        x: Float,
        y: Float,
        lock: Boolean,
    ) {
        val view = previewView ?: return
        val cam = camera ?: return
        val point = view.meteringPointFactory.createPoint(x, y)
        val action = FocusMeteringAction.Builder(point).apply { if (lock) disableAutoCancel() }.build()
        cam.cameraControl.startFocusAndMetering(action)
    }

    fun cancelFocus() {
        camera?.cameraControl?.cancelFocusAndMetering()
    }

    fun takePhoto(prefs: AppPrefs) {
        val capture = imageCapture ?: return
        if (prefs.shutterSound) shutterSound.play(MediaActionSound.SHUTTER_CLICK)
        val stamp = "LUMEN_${timestamp()}"
        val folder = SavePath.photoPath(prefs.saveRoot, prefs.saveFolder)
        val mirror = frontFacing && prefs.mirrorFront
        val jpeg = photoOptions("$stamp.jpg", "image/jpeg", folder, mirror)
        val dng = photoOptions("$stamp.dng", "image/x-adobe-dng", folder, false)
        when (activeFormat) {
            PhotoFormat.RAW_JPEG -> capture.takePicture(dng, jpeg, mainExecutor, photoCallback)
            PhotoFormat.RAW -> capture.takePicture(dng, mainExecutor, photoCallback)
            PhotoFormat.JPEG, PhotoFormat.ULTRA_HDR -> capture.takePicture(jpeg, mainExecutor, photoCallback)
        }
    }

    @SuppressLint("MissingPermission")
    fun startRecording(prefs: AppPrefs) {
        val capture = videoCapture ?: return
        if (recording != null) return
        val values =
            ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, "LUMEN_${timestamp()}")
                put(MediaStore.MediaColumns.MIME_TYPE, "video/mp4")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.MediaColumns.RELATIVE_PATH, SavePath.videoPath(prefs.saveRoot, prefs.saveFolder))
                }
            }
        val output =
            MediaStoreOutputOptions
                .Builder(appContext.contentResolver, MediaStore.Video.Media.EXTERNAL_CONTENT_URI)
                .setContentValues(values)
                .build()
        var pending = capture.output.prepareRecording(appContext, output)
        if (hasPermission(Manifest.permission.RECORD_AUDIO)) pending = pending.withAudioEnabled()
        recording = pending.start(mainExecutor, ::onRecordEvent)
    }

    fun pauseRecording() = recording?.pause()

    fun resumeRecording() = recording?.resume()

    fun stopRecording() {
        recording?.stop()
        recording = null
    }

    private fun photoOptions(
        fileName: String,
        mime: String,
        folder: String,
        mirror: Boolean,
    ): ImageCapture.OutputFileOptions {
        val values =
            ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                put(MediaStore.MediaColumns.MIME_TYPE, mime)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.MediaColumns.RELATIVE_PATH, folder)
                }
            }
        val metadata = ImageCapture.Metadata().apply { isReversedHorizontal = mirror }
        return ImageCapture.OutputFileOptions
            .Builder(appContext.contentResolver, MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
            .setMetadata(metadata)
            .build()
    }

    private fun onRecordEvent(event: VideoRecordEvent) {
        when (event) {
            is VideoRecordEvent.Status ->
                onEvent(CameraEvent.RecordingProgress(event.recordingStats.recordedDurationNanos / NANOS_PER_MS))
            is VideoRecordEvent.Finalize -> {
                recording = null
                if (event.hasError()) {
                    onEvent(CameraEvent.Failed(CameraEvent.Reason.VIDEO))
                } else {
                    onEvent(CameraEvent.VideoSaved(event.outputResults.outputUri))
                }
            }
            else -> Unit
        }
    }

    @Suppress("SpreadOperator") // CameraX takes the use cases as varargs.
    private fun bindAll(
        cameraProvider: ProcessCameraProvider,
        owner: LifecycleOwner,
        selector: CameraSelector,
        cases: List<UseCase>,
    ): Camera = cameraProvider.bindToLifecycle(owner, selector, *cases.toTypedArray())

    private fun buildUseCases(
        view: PreviewView,
        settings: CameraSettings,
        prefs: AppPrefs,
        hq: HqSupport,
    ): List<UseCase> {
        val video = settings.mode == CaptureMode.VIDEO
        val ratioStrategy =
            if (video || prefs.aspect == AspectSetting.RATIO_16_9) {
                AspectRatioStrategy.RATIO_16_9_FALLBACK_AUTO_STRATEGY
            } else {
                AspectRatioStrategy.RATIO_4_3_FALLBACK_AUTO_STRATEGY
            }
        val preview =
            Preview
                .Builder()
                .setResolutionSelector(ResolutionSelector.Builder().setAspectRatioStrategy(ratioStrategy).build())
                .build()
                .also { it.surfaceProvider = view.surfaceProvider }
        if (video) {
            val recorder = Recorder.Builder().setQualitySelector(prefs.videoQuality.toSelector()).build()
            videoCapture = VideoCapture.withOutput(recorder)
            imageCapture = null
            return listOf(preview, requireNotNull(videoCapture))
        }
        val capture = buildImageCapture(ratioStrategy, prefs, hq)
        imageCapture = capture
        videoCapture = null
        return listOf(preview, capture)
    }

    /** Quality first: full ISP processing, highest resolution, and high-quality NR/edge/tonemap on stills. */
    private fun buildImageCapture(
        ratioStrategy: AspectRatioStrategy,
        prefs: AppPrefs,
        hq: HqSupport,
    ): ImageCapture {
        val resolution =
            ResolutionSelector
                .Builder()
                .setAspectRatioStrategy(ratioStrategy)
                .setResolutionStrategy(ResolutionStrategy.HIGHEST_AVAILABLE_STRATEGY)
                .apply {
                    if (prefs.maxResolution) {
                        setAllowedResolutionMode(ResolutionSelector.PREFER_HIGHER_RESOLUTION_OVER_CAPTURE_RATE)
                    }
                }.build()
        val builder =
            ImageCapture
                .Builder()
                .setCaptureMode(ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY)
                .setResolutionSelector(resolution)
                .setJpegQuality(JPEG_QUALITY)
                .setOutputFormat(activeFormat.toOutputFormat())
        val extender = Camera2Interop.Extender(builder)
        if (hq.noiseReduction) {
            extender.setCaptureRequestOption(
                CaptureRequest.NOISE_REDUCTION_MODE,
                CameraMetadata.NOISE_REDUCTION_MODE_HIGH_QUALITY,
            )
        }
        if (hq.edge) {
            extender.setCaptureRequestOption(CaptureRequest.EDGE_MODE, CameraMetadata.EDGE_MODE_HIGH_QUALITY)
        }
        if (hq.hotPixel) {
            extender.setCaptureRequestOption(CaptureRequest.HOT_PIXEL_MODE, CameraMetadata.HOT_PIXEL_MODE_HIGH_QUALITY)
        }
        if (hq.aberration) {
            extender.setCaptureRequestOption(
                CaptureRequest.COLOR_CORRECTION_ABERRATION_MODE,
                CameraMetadata.COLOR_CORRECTION_ABERRATION_MODE_HIGH_QUALITY,
            )
        }
        if (hq.tonemap) {
            extender.setCaptureRequestOption(CaptureRequest.TONEMAP_MODE, CameraMetadata.TONEMAP_MODE_HIGH_QUALITY)
        }
        if (hq.shading) {
            extender.setCaptureRequestOption(CaptureRequest.SHADING_MODE, CameraMetadata.SHADING_MODE_HIGH_QUALITY)
        }
        return builder.build()
    }

    private fun requestOptions(
        settings: CameraSettings,
        caps: CameraCaps,
    ): CaptureRequestOptions {
        val builder = CaptureRequestOptions.Builder()
        builder.addManualOptions(settings, caps)
        builder.addLockOptions(settings)
        builder.addColorOptions(settings)
        if (settings.whiteBalance != WhiteBalance.AUTO) {
            builder.setCaptureRequestOption(CaptureRequest.CONTROL_AWB_MODE, settings.whiteBalance.mode)
        }
        return builder.build()
    }

    private fun CaptureRequestOptions.Builder.addManualOptions(
        settings: CameraSettings,
        caps: CameraCaps,
    ) {
        if (settings.manualExposure && caps.manualSensor) {
            setCaptureRequestOption(CaptureRequest.CONTROL_AE_MODE, CameraMetadata.CONTROL_AE_MODE_OFF)
            setCaptureRequestOption(CaptureRequest.SENSOR_SENSITIVITY, settings.iso)
            setCaptureRequestOption(CaptureRequest.SENSOR_EXPOSURE_TIME, settings.shutterNs)
            setCaptureRequestOption(
                CaptureRequest.SENSOR_FRAME_DURATION,
                max(settings.shutterNs, MIN_FRAME_DURATION_NS),
            )
        }
        if (settings.manualFocus && caps.canManualFocus) {
            setCaptureRequestOption(CaptureRequest.CONTROL_AF_MODE, CameraMetadata.CONTROL_AF_MODE_OFF)
            setCaptureRequestOption(CaptureRequest.LENS_FOCUS_DISTANCE, settings.focusDiopters)
        }
    }

    private fun CaptureRequestOptions.Builder.addLockOptions(settings: CameraSettings) {
        if (settings.aeLock) setCaptureRequestOption(CaptureRequest.CONTROL_AE_LOCK, true)
        if (settings.awbLock) setCaptureRequestOption(CaptureRequest.CONTROL_AWB_LOCK, true)
    }

    private fun CaptureRequestOptions.Builder.addColorOptions(settings: CameraSettings) {
        when (settings.colorMode) {
            ColorMode.STANDARD -> Unit
            ColorMode.PUNCH -> {
                setCaptureRequestOption(CaptureRequest.TONEMAP_MODE, CameraMetadata.TONEMAP_MODE_CONTRAST_CURVE)
                setCaptureRequestOption(CaptureRequest.TONEMAP_CURVE, punchCurve)
            }
            ColorMode.MONO ->
                setCaptureRequestOption(
                    CaptureRequest.CONTROL_EFFECT_MODE,
                    CameraMetadata.CONTROL_EFFECT_MODE_MONO,
                )
            ColorMode.SEPIA ->
                setCaptureRequestOption(
                    CaptureRequest.CONTROL_EFFECT_MODE,
                    CameraMetadata.CONTROL_EFFECT_MODE_SEPIA,
                )
            ColorMode.NEGATIVE ->
                setCaptureRequestOption(CaptureRequest.CONTROL_EFFECT_MODE, CameraMetadata.CONTROL_EFFECT_MODE_NEGATIVE)
        }
    }

    private fun cameraInfoOrNull(
        cameraProvider: ProcessCameraProvider,
        selector: CameraSelector,
    ): CameraInfo? = runCatching { cameraProvider.getCameraInfo(selector) }.getOrNull()

    private fun supportedExtensions(
        manager: ExtensionsManager,
        base: CameraSelector,
    ): Set<Extension> =
        Extension.entries
            .filter { it != Extension.NONE && manager.isExtensionAvailable(base, it.toMode()) }
            .toSet()

    /** Formats this camera can save. JPEG is always available. */
    private fun outputFormats(info: CameraInfo?): Set<PhotoFormat> {
        val supported =
            info?.let {
                runCatching {
                    ImageCapture
                        .getImageCaptureCapabilities(
                            it,
                        ).supportedOutputFormats
                }.getOrNull()
            }
                ?: emptySet()
        return PhotoFormat.entries.filter { it == PhotoFormat.JPEG || it.toOutputFormat() in supported }.toSet()
    }

    private fun readHq(info: Camera2CameraInfo) =
        HqSupport(
            noiseReduction =
                info.supports(
                    CameraCharacteristics.NOISE_REDUCTION_AVAILABLE_NOISE_REDUCTION_MODES,
                    CameraMetadata.NOISE_REDUCTION_MODE_HIGH_QUALITY,
                ),
            edge =
                info.supports(
                    CameraCharacteristics.EDGE_AVAILABLE_EDGE_MODES,
                    CameraMetadata.EDGE_MODE_HIGH_QUALITY,
                ),
            hotPixel =
                info.supports(
                    CameraCharacteristics.HOT_PIXEL_AVAILABLE_HOT_PIXEL_MODES,
                    CameraMetadata.HOT_PIXEL_MODE_HIGH_QUALITY,
                ),
            aberration =
                info.supports(
                    CameraCharacteristics.COLOR_CORRECTION_AVAILABLE_ABERRATION_MODES,
                    CameraMetadata.COLOR_CORRECTION_ABERRATION_MODE_HIGH_QUALITY,
                ),
            tonemap =
                info.supports(
                    CameraCharacteristics.TONEMAP_AVAILABLE_TONE_MAP_MODES,
                    CameraMetadata.TONEMAP_MODE_HIGH_QUALITY,
                ),
            shading =
                info.supports(
                    CameraCharacteristics.SHADING_AVAILABLE_MODES,
                    CameraMetadata.SHADING_MODE_HIGH_QUALITY,
                ),
        )

    private fun Camera2CameraInfo.supports(
        key: CameraCharacteristics.Key<IntArray>,
        mode: Int,
    ): Boolean = getCameraCharacteristic(key)?.contains(mode) == true

    private fun readColorModes(info: Camera2CameraInfo): List<ColorMode> {
        val effects = info.getCameraCharacteristic(CameraCharacteristics.CONTROL_AVAILABLE_EFFECTS)
        val toneModes = info.getCameraCharacteristic(CameraCharacteristics.TONEMAP_AVAILABLE_TONE_MAP_MODES)
        val curvePoints = info.getCameraCharacteristic(CameraCharacteristics.TONEMAP_MAX_CURVE_POINTS) ?: 0
        return buildList {
            add(ColorMode.STANDARD)
            if (toneModes?.contains(CameraMetadata.TONEMAP_MODE_CONTRAST_CURVE) == true &&
                curvePoints >= ColorMath.CURVE_POINTS
            ) {
                add(ColorMode.PUNCH)
            }
            if (effects?.contains(CameraMetadata.CONTROL_EFFECT_MODE_MONO) == true) add(ColorMode.MONO)
            if (effects?.contains(CameraMetadata.CONTROL_EFFECT_MODE_SEPIA) == true) add(ColorMode.SEPIA)
            if (effects?.contains(CameraMetadata.CONTROL_EFFECT_MODE_NEGATIVE) == true) add(ColorMode.NEGATIVE)
        }
    }

    private fun readCaps(
        bound: Camera,
        info: Camera2CameraInfo,
        supportedExtensions: Set<Extension>,
        formats: Set<PhotoFormat>,
    ): CameraCaps {
        val ev = bound.cameraInfo.exposureState
        val zoom = bound.cameraInfo.zoomState.value
        val iso = info.getCameraCharacteristic(CameraCharacteristics.SENSOR_INFO_SENSITIVITY_RANGE)
        val exposure = info.getCameraCharacteristic(CameraCharacteristics.SENSOR_INFO_EXPOSURE_TIME_RANGE)
        val abilities = info.getCameraCharacteristic(CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES)
        val awbModes = info.getCameraCharacteristic(CameraCharacteristics.CONTROL_AWB_AVAILABLE_MODES)
        val pixelArray = info.getCameraCharacteristic(CameraCharacteristics.SENSOR_INFO_PIXEL_ARRAY_SIZE)
        val manual =
            abilities?.contains(CameraMetadata.REQUEST_AVAILABLE_CAPABILITIES_MANUAL_SENSOR) == true &&
                iso != null &&
                exposure != null
        return CameraCaps(
            zoomMin = zoom?.minZoomRatio ?: 1f,
            zoomMax = zoom?.maxZoomRatio ?: 1f,
            evMin = ev.exposureCompensationRange.lower,
            evMax = ev.exposureCompensationRange.upper,
            evStep = ev.exposureCompensationStep.toFloat(),
            isoMin = iso?.lower ?: 100,
            isoMax = iso?.upper ?: 100,
            shutterMinNs = exposure?.lower ?: 125_000L,
            shutterMaxNs = exposure?.upper ?: 1_000_000_000L,
            minFocusDiopters =
                info.getCameraCharacteristic(CameraCharacteristics.LENS_INFO_MINIMUM_FOCUS_DISTANCE) ?: 0f,
            manualSensor = manual,
            hasFlash = bound.cameraInfo.hasFlashUnit(),
            aeLock = info.getCameraCharacteristic(CameraCharacteristics.CONTROL_AE_LOCK_AVAILABLE) == true,
            awbLock = info.getCameraCharacteristic(CameraCharacteristics.CONTROL_AWB_LOCK_AVAILABLE) == true,
            whiteBalances =
                WhiteBalance.entries.filter { wb ->
                    wb == WhiteBalance.AUTO ||
                        awbModes?.contains(wb.mode) == true
                },
            colorModes = readColorModes(info),
            extensions = supportedExtensions,
            outputFormats = formats,
            hq = readHq(info),
            hardwareLevel = hardwareLevel(info),
            sensorWidth = pixelArray?.width ?: 0,
            sensorHeight = pixelArray?.height ?: 0,
        )
    }

    private fun hardwareLevel(info: Camera2CameraInfo): String =
        when (info.getCameraCharacteristic(CameraCharacteristics.INFO_SUPPORTED_HARDWARE_LEVEL)) {
            CameraMetadata.INFO_SUPPORTED_HARDWARE_LEVEL_LEGACY -> "LEGACY"
            CameraMetadata.INFO_SUPPORTED_HARDWARE_LEVEL_LIMITED -> "LIMITED"
            CameraMetadata.INFO_SUPPORTED_HARDWARE_LEVEL_FULL -> "FULL"
            CameraMetadata.INFO_SUPPORTED_HARDWARE_LEVEL_3 -> "LEVEL_3"
            CameraMetadata.INFO_SUPPORTED_HARDWARE_LEVEL_EXTERNAL -> "EXTERNAL"
            else -> "unknown"
        }

    private fun hasPermission(permission: String) =
        ContextCompat.checkSelfPermission(appContext, permission) == PackageManager.PERMISSION_GRANTED

    private fun timestamp() = SimpleDateFormat("yyyyMMdd_HHmmss_SSS", Locale.US).format(Date())

    private fun baseSelector(lens: Lens): CameraSelector =
        CameraSelector
            .Builder()
            .requireLensFacing(
                if (lens ==
                    Lens.FRONT
                ) {
                    CameraSelector.LENS_FACING_FRONT
                } else {
                    CameraSelector.LENS_FACING_BACK
                },
            ).build()

    private fun Extension.toMode(): Int =
        when (this) {
            Extension.AUTO -> ExtensionMode.AUTO
            Extension.HDR -> ExtensionMode.HDR
            Extension.NIGHT -> ExtensionMode.NIGHT
            Extension.PORTRAIT -> ExtensionMode.BOKEH
            Extension.NONE -> ExtensionMode.NONE
        }

    private fun PhotoFormat.toOutputFormat(): Int =
        when (this) {
            PhotoFormat.JPEG -> ImageCapture.OUTPUT_FORMAT_JPEG
            PhotoFormat.ULTRA_HDR -> ImageCapture.OUTPUT_FORMAT_JPEG_ULTRA_HDR
            PhotoFormat.RAW_JPEG -> ImageCapture.OUTPUT_FORMAT_RAW_JPEG
            PhotoFormat.RAW -> ImageCapture.OUTPUT_FORMAT_RAW
        }

    private fun FlashSetting.toImageCaptureMode(): Int =
        when (this) {
            FlashSetting.OFF -> ImageCapture.FLASH_MODE_OFF
            FlashSetting.AUTO -> ImageCapture.FLASH_MODE_AUTO
            FlashSetting.ON -> ImageCapture.FLASH_MODE_ON
        }

    private fun VideoQuality.toSelector(): QualitySelector {
        val quality =
            when (this) {
                VideoQuality.AUTO -> return QualitySelector.from(Quality.HIGHEST)
                VideoQuality.HD -> Quality.HD
                VideoQuality.FHD -> Quality.FHD
                VideoQuality.UHD -> Quality.UHD
            }
        return QualitySelector.from(quality, FallbackStrategy.lowerQualityOrHigherThan(quality))
    }

    private companion object {
        const val NANOS_PER_MS = 1_000_000L
        const val MIN_FRAME_DURATION_NS = 33_333_333L
        const val JPEG_QUALITY = 98
    }
}
