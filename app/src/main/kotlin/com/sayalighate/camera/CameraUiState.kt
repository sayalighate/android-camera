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
import com.sayalighate.camera.model.PresetId
import com.sayalighate.camera.model.VideoQuality

enum class RecordingState { IDLE, ACTIVE, PAUSED }

enum class ProTab { ISO, SHUTTER, EV, WB, FOCUS }

/** The controls shown for each capture mode. */
fun CaptureMode.tabs(): List<ProTab> =
    when (this) {
        CaptureMode.PRO -> ProTab.entries
        CaptureMode.PHOTO, CaptureMode.VIDEO -> listOf(ProTab.EV, ProTab.WB)
    }

/** Changing any field rebinds the camera use cases. */
data class BindKey(
    val mode: CaptureMode,
    val lens: Lens,
    val extension: Extension,
    val aspect: AspectSetting,
    val quality: VideoQuality,
    val ultraHdr: Boolean,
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
    val thumbnail: Bitmap? = null,
    val lastMedia: Uri? = null,
    val shots: Int = 0,
    val showSettings: Boolean = false,
    @StringRes val message: Int? = null,
) {
    val bindKey: BindKey
        get() =
            BindKey(
                settings.mode,
                settings.lens,
                settings.extension,
                prefs.aspect,
                prefs.videoQuality,
                prefs.ultraHdr,
            )
}
