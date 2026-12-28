package com.sayalighate.camera.camera

import android.Manifest
import android.annotation.SuppressLint
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraMetadata
import android.hardware.camera2.CaptureRequest
import android.os.Build
import android.provider.MediaStore
import androidx.annotation.OptIn
import androidx.camera.camera2.interop.Camera2CameraControl
import androidx.camera.camera2.interop.Camera2CameraInfo
import androidx.camera.camera2.interop.CaptureRequestOptions
import androidx.camera.camera2.interop.ExperimentalCamera2Interop
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalImageCaptureOutputFormat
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
import com.sayalighate.camera.model.Extension
import com.sayalighate.camera.model.FlashSetting
import com.sayalighate.camera.model.Lens
import com.sayalighate.camera.model.VideoQuality
import com.sayalighate.camera.model.WhiteBalance
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.max

/**
 * Owns the CameraX session. Call from the main thread only.
 * Manual controls go through Camera2 interop so they apply to preview and still capture without rebinding.
 */
@OptIn(ExperimentalCamera2Interop::class, ExperimentalImageCaptureOutputFormat::class)
class CameraController(
    context: Context,
    private val onEvent: (CameraEvent) -> Unit,
) {
    private val appContext = context.applicationContext
    private val mainExecutor = ContextCompat.getMainExecutor(appContext)
    private var provider: ProcessCameraProvider? = null
    private var extensions: ExtensionsManager? = null
    private var previewView: PreviewView? = null
    private var camera: Camera? = null
    private var imageCapture: ImageCapture? = null
    private var videoCapture: VideoCapture<Recorder>? = null
    private var recording: Recording? = null
    private var frontFacing = false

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
            extensions
                ?: ExtensionsManager.getInstanceAsync(appContext, cameraProvider).await(mainExecutor)
        extensions = extManager

        cameraProvider.unbindAll()
        stopRecording()
        val base = baseSelector(settings.lens)
        if (base.filter(cameraProvider.availableCameraInfos).isEmpty()) {
            onEvent(CameraEvent.Failed(CameraEvent.Reason.CAMERA))
            return CameraCaps()
        }
        frontFacing = settings.lens == Lens.FRONT
        val characteristics = characteristicsOf(cameraProvider, base)
        val supportedExtensions = supportedExtensions(extManager, base)
        val useExtension = settings.extension.takeIf { it in supportedExtensions && settings.mode == CaptureMode.PHOTO }
        val selector = useExtension?.let { extManager.getExtensionEnabledCameraSelector(base, it.toMode()) } ?: base
        val ultraHdrOk = ultraHdrSupported(cameraProvider, base)

        val cases = buildUseCases(view, settings, prefs, ultraHdrOk && prefs.ultraHdr && useExtension == null)
        val bound =
            runCatching {
                @Suppress("SpreadOperator")
                cameraProvider.bindToLifecycle(owner, selector, *cases.toTypedArray())
            }.getOrElse {
                onEvent(CameraEvent.Failed(CameraEvent.Reason.CAMERA))
                return CameraCaps()
            }
        camera = bound
        return readCaps(bound, characteristics, supportedExtensions, ultraHdrOk)
    }

    fun detach() {
        stopRecording()
        provider?.unbindAll()
        camera = null
        imageCapture = null
        videoCapture = null
        previewView = null
    }

    /** Pushes zoom, exposure, flash and manual overrides to the running camera. */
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

    fun focusAt(
        x: Float,
        y: Float,
    ) {
        val view = previewView ?: return
        val cam = camera ?: return
        val point = view.meteringPointFactory.createPoint(x, y)
        cam.cameraControl.startFocusAndMetering(FocusMeteringAction.Builder(point).build())
    }

    fun takePhoto() {
        val capture = imageCapture ?: return
        val values =
            ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, "LUMEN_${timestamp()}")
                put(MediaStore.MediaColumns.MIME_TYPE, "image/jpeg")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.MediaColumns.RELATIVE_PATH, "Pictures/$ALBUM")
                }
            }
        val metadata = ImageCapture.Metadata().apply { isReversedHorizontal = frontFacing }
        val options =
            ImageCapture.OutputFileOptions
                .Builder(appContext.contentResolver, MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                .setMetadata(metadata)
                .build()
        capture.takePicture(
            options,
            mainExecutor,
            object : ImageCapture.OnImageSavedCallback {
                override fun onImageSaved(output: ImageCapture.OutputFileResults) {
                    output.savedUri?.let { onEvent(CameraEvent.PhotoSaved(it)) }
                        ?: onEvent(CameraEvent.Failed(CameraEvent.Reason.PHOTO))
                }

                override fun onError(exception: ImageCaptureException) {
                    onEvent(CameraEvent.Failed(CameraEvent.Reason.PHOTO))
                }
            },
        )
    }

    @SuppressLint("MissingPermission")
    fun startRecording() {
        val capture = videoCapture ?: return
        if (recording != null) return
        val values =
            ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, "LUMEN_${timestamp()}")
                put(MediaStore.MediaColumns.MIME_TYPE, "video/mp4")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    put(MediaStore.MediaColumns.RELATIVE_PATH, "Movies/$ALBUM")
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

    private fun buildUseCases(
        view: PreviewView,
        settings: CameraSettings,
        prefs: AppPrefs,
        ultraHdr: Boolean,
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
        val capture =
            ImageCapture
                .Builder()
                .setCaptureMode(
                    if (settings.mode == CaptureMode.PRO) {
                        ImageCapture.CAPTURE_MODE_MAXIMIZE_QUALITY
                    } else {
                        ImageCapture.CAPTURE_MODE_MINIMIZE_LATENCY
                    },
                ).setResolutionSelector(
                    ResolutionSelector
                        .Builder()
                        .setAspectRatioStrategy(ratioStrategy)
                        .setResolutionStrategy(ResolutionStrategy.HIGHEST_AVAILABLE_STRATEGY)
                        .build(),
                ).apply { if (ultraHdr) setOutputFormat(ImageCapture.OUTPUT_FORMAT_JPEG_ULTRA_HDR) }
                .build()
        imageCapture = capture
        videoCapture = null
        return listOf(preview, capture)
    }

    private fun requestOptions(
        settings: CameraSettings,
        caps: CameraCaps,
    ): CaptureRequestOptions {
        val builder = CaptureRequestOptions.Builder()
        if (settings.manualExposure && caps.manualSensor) {
            builder.setCaptureRequestOption(CaptureRequest.CONTROL_AE_MODE, CameraMetadata.CONTROL_AE_MODE_OFF)
            builder.setCaptureRequestOption(CaptureRequest.SENSOR_SENSITIVITY, settings.iso)
            builder.setCaptureRequestOption(CaptureRequest.SENSOR_EXPOSURE_TIME, settings.shutterNs)
            builder.setCaptureRequestOption(
                CaptureRequest.SENSOR_FRAME_DURATION,
                max(settings.shutterNs, MIN_FRAME_DURATION_NS),
            )
        }
        if (settings.manualFocus && caps.canManualFocus) {
            builder.setCaptureRequestOption(CaptureRequest.CONTROL_AF_MODE, CameraMetadata.CONTROL_AF_MODE_OFF)
            builder.setCaptureRequestOption(CaptureRequest.LENS_FOCUS_DISTANCE, settings.focusDiopters)
        }
        if (settings.whiteBalance != WhiteBalance.AUTO) {
            builder.setCaptureRequestOption(CaptureRequest.CONTROL_AWB_MODE, settings.whiteBalance.mode)
        }
        return builder.build()
    }

    private fun characteristicsOf(
        cameraProvider: ProcessCameraProvider,
        base: CameraSelector,
    ): Camera2CameraInfo = Camera2CameraInfo.from(base.filter(cameraProvider.availableCameraInfos).first())

    private fun supportedExtensions(
        manager: ExtensionsManager,
        base: CameraSelector,
    ): Set<Extension> =
        Extension.entries
            .filter { it != Extension.NONE && manager.isExtensionAvailable(base, it.toMode()) }
            .toSet()

    private fun ultraHdrSupported(
        cameraProvider: ProcessCameraProvider,
        base: CameraSelector,
    ): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) return false
        val info = base.filter(cameraProvider.availableCameraInfos).firstOrNull() ?: return false
        return ImageCapture.OUTPUT_FORMAT_JPEG_ULTRA_HDR in
            ImageCapture.getImageCaptureCapabilities(info).supportedOutputFormats
    }

    private fun readCaps(
        bound: Camera,
        info: Camera2CameraInfo,
        supportedExtensions: Set<Extension>,
        ultraHdr: Boolean,
    ): CameraCaps {
        val ev = bound.cameraInfo.exposureState
        val zoom = bound.cameraInfo.zoomState.value
        val iso = info.getCameraCharacteristic(CameraCharacteristics.SENSOR_INFO_SENSITIVITY_RANGE)
        val exposure = info.getCameraCharacteristic(CameraCharacteristics.SENSOR_INFO_EXPOSURE_TIME_RANGE)
        val abilities = info.getCameraCharacteristic(CameraCharacteristics.REQUEST_AVAILABLE_CAPABILITIES)
        val awbModes = info.getCameraCharacteristic(CameraCharacteristics.CONTROL_AWB_AVAILABLE_MODES)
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
            whiteBalances =
                WhiteBalance.entries.filter { wb ->
                    wb == WhiteBalance.AUTO ||
                        awbModes?.contains(wb.mode) == true
                },
            extensions = supportedExtensions,
            ultraHdr = ultraHdr,
        )
    }

    private fun hasPermission(permission: String) =
        ContextCompat.checkSelfPermission(appContext, permission) == PackageManager.PERMISSION_GRANTED

    private fun timestamp() = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())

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
            Extension.HDR -> ExtensionMode.HDR
            Extension.NIGHT -> ExtensionMode.NIGHT
            Extension.PORTRAIT -> ExtensionMode.BOKEH
            Extension.NONE -> ExtensionMode.NONE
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
        const val ALBUM = "Lumen"
        const val NANOS_PER_MS = 1_000_000L
        const val MIN_FRAME_DURATION_NS = 33_333_333L
    }
}
