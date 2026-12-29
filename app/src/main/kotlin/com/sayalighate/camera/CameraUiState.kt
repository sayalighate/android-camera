package com.sayalighate.camera

import android.graphics.Bitmap
import android.net.Uri
import androidx.annotation.StringRes
import com.sayalighate.camera.model.AppPrefs
import com.sayalighate.camera.model.AspectSetting
import com.sayalighate.camera.model.CameraCaps
import com.sayalighate.camera.model.CameraSettings
import com.sayalighate.camera.model.CaptureMode
import com.sayalighate.camera.model.Extension
import com.sayalighate.camera.model.Lens
import com.sayalighate.camera.model.PhotoFormat
import com.sayalighate.camera.model.PresetId
import com.sayalighate.camera.model.VideoQuality

enum class RecordingState { IDLE, ACTIVE, PAUSED }

enum class ProTab { ISO, SHUTTER, EV, WB, FOCUS, ENHANCE, COLOR, LOCK }

/** The controls shown for each capture mode. */
fun CaptureMode.tabs(): List<ProTab> =
    when (this) {
        CaptureMode.PRO ->
            listOf(ProTab.ISO, ProTab.SHUTTER, ProTab.EV, ProTab.WB, ProTab.FOCUS, ProTab.COLOR, ProTab.LOCK)
        CaptureMode.PHOTO -> listOf(ProTab.ENHANCE, ProTab.EV, ProTab.WB, ProTab.COLOR, ProTab.LOCK)
        CaptureMode.VIDEO -> listOf(ProTab.EV, ProTab.WB, ProTab.COLOR, ProTab.LOCK)
    }

/** Changing any field rebinds the camera use cases. */
data class BindKey(
    val mode: CaptureMode,
    val lens: Lens,
    val extension: Extension,
    val aspect: AspectSetting,
    val quality: VideoQuality,
    val format: PhotoFormat,
    val maxResolution: Boolean,
)

data class CameraUiState(
    val settings: CameraSettings = CameraSettings(),
    val prefs: AppPrefs = AppPrefs(),
    val caps: CameraCaps = CameraCaps(),
    val preset: PresetId? = null,
    val proTab: ProTab? = null,
    val recording: RecordingState = RecordingState.IDLE,
    val recordedMs: Long = 0,
    val countdown: Int? = null,
    val burstCount: Int = 0,
    val thumbnail: Bitmap? = null,
    val lastMedia: Uri? = null,
    val shots: Int = 0,
    val showSettings: Boolean = false,
    @StringRes val message: Int? = null,
) {
    /** RAW output turns vendor processing off, so the enhance control explains that instead. */
    val rawActive: Boolean get() = prefs.photoFormat.isRaw && prefs.photoFormat in caps.outputFormats

    val bindKey: BindKey
        get() =
            BindKey(
                settings.mode,
                settings.lens,
                settings.extension,
                prefs.aspect,
                prefs.videoQuality,
                prefs.photoFormat,
                prefs.maxResolution,
            )
}
