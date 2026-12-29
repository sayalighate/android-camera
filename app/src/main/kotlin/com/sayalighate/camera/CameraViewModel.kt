package com.sayalighate.camera

import android.app.Application
import android.graphics.Bitmap
import android.net.Uri
import android.os.Build
import android.util.Size
import androidx.camera.view.PreviewView
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.viewModelScope
import com.sayalighate.camera.camera.CameraController
import com.sayalighate.camera.camera.CameraEvent
import com.sayalighate.camera.camera.PrefsStore
import com.sayalighate.camera.model.AppPrefs
import com.sayalighate.camera.model.CameraSettings
import com.sayalighate.camera.model.CaptureMode
import com.sayalighate.camera.model.ColorMode
import com.sayalighate.camera.model.Extension
import com.sayalighate.camera.model.Lens
import com.sayalighate.camera.model.PresetId
import com.sayalighate.camera.model.Presets
import com.sayalighate.camera.model.TimerSetting
import com.sayalighate.camera.model.VolumeKeyAction
import com.sayalighate.camera.model.WhiteBalance
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull

class CameraViewModel(
    app: Application,
) : AndroidViewModel(app) {
    private val store = PrefsStore(app)
    private val controller = CameraController(app, ::onCameraEvent)
    private val mutableState = MutableStateFlow(CameraUiState(prefs = store.load()))
    private var countdownJob: Job? = null
    private var burstJob: Job? = null
    private var pendingShot: CompletableDeferred<Unit>? = null

    val state: StateFlow<CameraUiState> = mutableState.asStateFlow()

    suspend fun bind(
        owner: LifecycleOwner,
        view: PreviewView,
    ) {
        val current = mutableState.value
        val caps = controller.bind(owner, view, current.settings, current.prefs)
        mutableState.update { it.copy(caps = caps, settings = it.settings.coerce(caps)) }
        controller.apply(mutableState.value.settings, caps)
    }

    fun detach() = controller.detach()

    fun setRotation(rotation: Int) = controller.setTargetRotation(rotation)

    fun setMode(mode: CaptureMode) = edit { it.copy(mode = mode) }

    fun toggleLens() = edit { it.copy(lens = if (it.lens == Lens.BACK) Lens.FRONT else Lens.BACK, zoomRatio = 1f) }

    fun cycleFlash() = edit(keepPreset = true) { it.copy(flash = it.flash.next()) }

    fun cycleTimer() = edit(keepPreset = true) { it.copy(timer = it.timer.next()) }

    fun setZoom(zoom: Float) = edit(keepPreset = true) { it.copy(zoomRatio = zoom) }

    fun setEv(index: Int) = edit { it.copy(evIndex = index) }

    fun setWhiteBalance(wb: WhiteBalance) = edit { it.copy(whiteBalance = wb) }

    fun setColorMode(mode: ColorMode) = edit { it.copy(colorMode = mode) }

    fun setExtension(extension: Extension) = edit { it.copy(extension = extension) }

    fun setIso(iso: Int) = edit { it.copy(manualExposure = true, iso = iso) }

    fun setShutter(ns: Long) = edit { it.copy(manualExposure = true, shutterNs = ns) }

    fun setAutoExposure() = edit { it.copy(manualExposure = false) }

    fun setFocus(diopters: Float) = edit { it.copy(manualFocus = true, focusDiopters = diopters) }

    fun setAutoFocus() = edit { it.copy(manualFocus = false) }

    fun toggleAeLock() = edit(keepPreset = true) { it.copy(aeLock = !it.aeLock) }

    fun toggleAwbLock() = edit(keepPreset = true) { it.copy(awbLock = !it.awbLock) }

    fun toggleFocusLock() {
        val locked = mutableState.value.settings.focusLock
        if (locked) controller.cancelFocus()
        edit(keepPreset = true) { it.copy(focusLock = !locked) }
    }

    /** A tap releases any lock first, otherwise it focuses at the point. */
    fun onViewfinderTap(
        x: Float,
        y: Float,
    ) {
        if (mutableState.value.settings.anyLock) {
            unlockAll()
        } else {
            controller.focusAt(x, y, lock = false)
        }
    }

    /** A long press locks exposure and focus at the point, like the stock camera. */
    fun onViewfinderLongPress(
        x: Float,
        y: Float,
    ) {
        controller.focusAt(x, y, lock = true)
        edit(keepPreset = true) { it.copy(aeLock = true, focusLock = true) }
    }

    fun unlockAll() {
        controller.cancelFocus()
        edit(keepPreset = true) { it.copy(aeLock = false, awbLock = false, focusLock = false) }
    }

    fun applyPreset(id: PresetId) {
        mutableState.update { s -> s.copy(settings = Presets.apply(id, s.settings, s.caps), preset = id) }
        pushLive()
    }

    fun selectTab(tab: ProTab) = mutableState.update { it.copy(proTab = if (it.proTab == tab) null else tab) }

    fun showSettings(show: Boolean) = mutableState.update { it.copy(showSettings = show) }

    fun updatePrefs(transform: (AppPrefs) -> AppPrefs) {
        val updated = transform(mutableState.value.prefs)
        store.save(updated)
        mutableState.update { it.copy(prefs = updated) }
    }

    fun dismissMessage() = mutableState.update { it.copy(message = null) }

    fun onShutter() {
        val s = mutableState.value
        when {
            s.countdown != null -> cancelCountdown()
            s.recording != RecordingState.IDLE -> stopRecording()
            s.settings.timer != TimerSetting.OFF -> startCountdown(s.settings.timer.seconds)
            else -> capture()
        }
    }

    /** Holding the shutter takes photos back to back, waiting for each one to save. */
    fun startBurst() {
        val s = mutableState.value
        if (!s.prefs.burstOnHold || s.settings.mode == CaptureMode.VIDEO || s.recording != RecordingState.IDLE) return
        burstJob?.cancel()
        burstJob =
            viewModelScope.launch {
                repeat(MAX_BURST) { index ->
                    val done = CompletableDeferred<Unit>()
                    pendingShot = done
                    mutableState.update { it.copy(burstCount = index + 1) }
                    capture()
                    withTimeoutOrNull(SHOT_TIMEOUT_MS) { done.await() }
                }
            }
    }

    fun stopBurst() {
        burstJob?.cancel()
        burstJob = null
        pendingShot = null
        mutableState.update { it.copy(burstCount = 0) }
    }

    /** Returns true when the volume key was used, so the system does not change the volume. */
    fun onVolumeKey(
        up: Boolean,
        repeatCount: Int,
    ): Boolean =
        when (mutableState.value.prefs.volumeKey) {
            VolumeKeyAction.SHUTTER -> {
                if (repeatCount == 0) onShutter()
                true
            }
            VolumeKeyAction.ZOOM -> {
                setZoom(mutableState.value.settings.zoomRatio * if (up) ZOOM_STEP else 1f / ZOOM_STEP)
                true
            }
            VolumeKeyAction.OFF -> false
        }

    fun togglePause() {
        when (mutableState.value.recording) {
            RecordingState.ACTIVE -> {
                controller.pauseRecording()
                mutableState.update { it.copy(recording = RecordingState.PAUSED) }
            }
            RecordingState.PAUSED -> {
                controller.resumeRecording()
                mutableState.update { it.copy(recording = RecordingState.ACTIVE) }
            }
            RecordingState.IDLE -> Unit
        }
    }

    override fun onCleared() {
        controller.detach()
        super.onCleared()
    }

    private fun capture() {
        val s = mutableState.value
        if (s.settings.mode == CaptureMode.VIDEO) {
            controller.startRecording(s.prefs)
            mutableState.update { it.copy(recording = RecordingState.ACTIVE, recordedMs = 0) }
        } else {
            controller.takePhoto(s.prefs)
            mutableState.update { it.copy(shots = it.shots + 1) }
        }
    }

    private fun stopRecording() {
        controller.stopRecording()
        mutableState.update { it.copy(recording = RecordingState.IDLE) }
    }

    private fun startCountdown(seconds: Int) {
        countdownJob?.cancel()
        countdownJob =
            viewModelScope.launch {
                for (remaining in seconds downTo 1) {
                    mutableState.update { it.copy(countdown = remaining) }
                    delay(ONE_SECOND_MS)
                }
                mutableState.update { it.copy(countdown = null) }
                capture()
            }
    }

    private fun cancelCountdown() {
        countdownJob?.cancel()
        mutableState.update { it.copy(countdown = null) }
    }

    private fun edit(
        keepPreset: Boolean = false,
        transform: (CameraSettings) -> CameraSettings,
    ) {
        mutableState.update { s ->
            s.copy(
                settings = transform(s.settings).coerce(s.caps),
                preset = if (keepPreset) s.preset else null,
            )
        }
        pushLive()
    }

    private fun pushLive() {
        val s = mutableState.value
        controller.apply(s.settings, s.caps)
    }

    private fun onCameraEvent(event: CameraEvent) {
        when (event) {
            is CameraEvent.PhotoSaved -> {
                pendingShot?.complete(Unit)
                onMediaSaved(event.uri)
            }
            is CameraEvent.VideoSaved -> {
                mutableState.update { it.copy(recording = RecordingState.IDLE) }
                onMediaSaved(event.uri)
            }
            is CameraEvent.RecordingProgress -> mutableState.update { it.copy(recordedMs = event.elapsedMs) }
            is CameraEvent.Failed -> onFailure(event.reason)
        }
    }

    private fun onFailure(reason: CameraEvent.Reason) {
        pendingShot?.complete(Unit)
        mutableState.update {
            it.copy(
                recording = RecordingState.IDLE,
                message =
                    when (reason) {
                        CameraEvent.Reason.CAMERA -> R.string.err_camera
                        CameraEvent.Reason.PHOTO -> R.string.err_photo
                        CameraEvent.Reason.VIDEO -> R.string.err_video
                    },
            )
        }
    }

    /** Keeps the previous thumbnail when a file (such as a DNG) cannot produce one. */
    private fun onMediaSaved(uri: Uri) {
        viewModelScope.launch {
            val thumb = withContext(Dispatchers.IO) { loadThumbnail(uri) }
            if (thumb != null) mutableState.update { it.copy(lastMedia = uri, thumbnail = thumb) }
        }
    }

    private fun loadThumbnail(uri: Uri): Bitmap? {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return null
        return runCatching {
            getApplication<Application>().contentResolver.loadThumbnail(uri, Size(THUMB_PX, THUMB_PX), null)
        }.getOrNull()
    }

    private companion object {
        const val ONE_SECOND_MS = 1000L
        const val THUMB_PX = 160
        const val MAX_BURST = 30
        const val SHOT_TIMEOUT_MS = 8000L
        const val ZOOM_STEP = 1.08f
    }
}
