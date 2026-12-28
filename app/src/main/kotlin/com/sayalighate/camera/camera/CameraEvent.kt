package com.sayalighate.camera.camera

import android.net.Uri

sealed interface CameraEvent {
    data class PhotoSaved(
        val uri: Uri,
    ) : CameraEvent

    data class VideoSaved(
        val uri: Uri,
    ) : CameraEvent

    data class RecordingProgress(
        val elapsedMs: Long,
    ) : CameraEvent

    data class Failed(
        val reason: Reason,
    ) : CameraEvent

    enum class Reason { CAMERA, PHOTO, VIDEO }
}
