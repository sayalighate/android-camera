package com.sayalighate.camera.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.sayalighate.camera.CameraUiState
import com.sayalighate.camera.CameraViewModel
import com.sayalighate.camera.R
import com.sayalighate.camera.RecordingState
import com.sayalighate.camera.model.CaptureMode
import com.sayalighate.camera.model.PhotoFormat
import com.sayalighate.camera.model.Presets
import com.sayalighate.camera.model.TimerSetting
import java.util.Locale

private const val MS_PER_SECOND = 1000L
private const val SECONDS_PER_MINUTE = 60L

@Composable
fun TopBar(
    state: CameraUiState,
    vm: CameraViewModel,
) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (state.recording != RecordingState.IDLE) {
            Box(Modifier.size(10.dp).clip(CircleShape).background(RecRed))
            Readout(formatElapsed(state.recordedMs))
        } else {
            if (state.caps.hasFlash) {
                ChipButton(
                    stringResource(state.settings.flash.label()),
                    state.settings.flash.ordinal != 0,
                    vm::cycleFlash,
                )
            }
            ChipButton(
                stringResource(state.settings.timer.label()),
                state.settings.timer != TimerSetting.OFF,
                vm::cycleTimer,
            )
            if (state.settings.mode != CaptureMode.VIDEO) {
                val format = state.prefs.photoFormat.takeIf { it in state.caps.outputFormats } ?: PhotoFormat.JPEG
                ChipButton(stringResource(format.badge()), format != PhotoFormat.JPEG, { vm.showSettings(true) })
            }
            if (state.settings.anyLock) ChipButton(stringResource(R.string.lock_active), true, vm::unlockAll)
        }
        Box(Modifier.weight(1f))
        if (state.burstCount > 0) Readout(stringResource(R.string.burst_count, state.burstCount))
        IconButton({ vm.showSettings(true) }) {
            Icon(Icons.Default.Settings, stringResource(R.string.cd_settings), tint = Color.White)
        }
    }
}

@Composable
fun BottomBar(
    state: CameraUiState,
    vm: CameraViewModel,
    onOpenGallery: () -> Unit,
) {
    val recording = state.recording != RecordingState.IDLE
    Column(Modifier.fillMaxWidth()) {
        if (!recording) ProPanel(state, vm)
        val presets = Presets.forMode(state.settings.mode)
        if (presets.isNotEmpty() && !recording) {
            LazyRow(
                Modifier.padding(top = 10.dp),
                contentPadding = PaddingValues(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(
                    presets,
                ) { id -> ChipButton(stringResource(id.label()), state.preset == id, { vm.applyPreset(id) }) }
            }
        }
        if (!recording) ModeSelector(state.settings.mode, vm::setMode)
        ShutterRow(state, vm, onOpenGallery)
    }
}

@Composable
private fun ModeSelector(
    current: CaptureMode,
    onSelect: (CaptureMode) -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().padding(top = 6.dp),
        horizontalArrangement = Arrangement.Center,
    ) {
        CaptureMode.entries.forEach { mode ->
            val selected = mode == current
            Column(
                Modifier.clickable { onSelect(mode) }.padding(horizontal = 18.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = stringResource(mode.label()),
                    color = if (selected) Amber else Color.White.copy(alpha = 0.75f),
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                )
                Box(
                    Modifier
                        .padding(top = 4.dp)
                        .width(18.dp)
                        .height(3.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(if (selected) Amber else Color.Transparent),
                )
            }
        }
    }
}

@Composable
private fun ShutterRow(
    state: CameraUiState,
    vm: CameraViewModel,
    onOpenGallery: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Thumbnail(state, onOpenGallery)
        ShutterButton(state, vm)
        if (state.recording == RecordingState.IDLE) {
            IconButton(vm::toggleLens, Modifier.size(48.dp).background(Chip, CircleShape)) {
                Icon(Icons.Default.Refresh, stringResource(R.string.cd_switch_camera), tint = Color.White)
            }
        } else {
            val label = if (state.recording == RecordingState.PAUSED) R.string.cd_resume else R.string.cd_pause
            ChipButton(stringResource(label), state.recording == RecordingState.PAUSED, vm::togglePause)
        }
    }
}

@Composable
private fun Thumbnail(
    state: CameraUiState,
    onClick: () -> Unit,
) {
    val shape = RoundedCornerShape(10.dp)
    Box(
        Modifier
            .size(
                48.dp,
            ).clip(shape)
            .background(Chip)
            .border(1.dp, Color.White.copy(alpha = 0.4f), shape)
            .clickable(onClick = onClick),
    ) {
        state.thumbnail?.let {
            Image(
                it.asImageBitmap(),
                stringResource(R.string.cd_gallery),
                Modifier.size(48.dp),
                contentScale = ContentScale.Crop,
            )
        }
    }
}

/** Tap takes a photo or toggles recording. Holding takes a burst when enabled. */
@Composable
private fun ShutterButton(
    state: CameraUiState,
    vm: CameraViewModel,
) {
    val video = state.settings.mode == CaptureMode.VIDEO
    val recording = state.recording != RecordingState.IDLE
    Box(
        Modifier
            .size(76.dp)
            .border(4.dp, Color.White, CircleShape)
            .padding(6.dp)
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        tryAwaitRelease()
                        vm.stopBurst()
                    },
                    onLongPress = { vm.startBurst() },
                    onTap = { vm.onShutter() },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        val fill = if (video) RecRed else Color.White
        val shape = if (recording) RoundedCornerShape(8.dp) else CircleShape
        val size = if (recording) 28.dp else 60.dp
        Box(Modifier.size(size).clip(shape).background(fill))
        if (state.countdown != null) Text("${state.countdown}", color = Color.Black)
    }
}

internal fun formatElapsed(ms: Long): String {
    val totalSeconds = ms / MS_PER_SECOND
    return String.format(Locale.US, "%02d:%02d", totalSeconds / SECONDS_PER_MINUTE, totalSeconds % SECONDS_PER_MINUTE)
}
