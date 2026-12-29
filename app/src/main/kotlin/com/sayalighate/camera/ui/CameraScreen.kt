package com.sayalighate.camera.ui

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.sayalighate.camera.CameraUiState
import com.sayalighate.camera.CameraViewModel
import com.sayalighate.camera.R
import com.sayalighate.camera.model.AspectSetting
import com.sayalighate.camera.model.CaptureMode
import com.sayalighate.camera.model.ProMath
import kotlinx.coroutines.delay
import kotlin.math.abs

private const val RATIO_4_3 = 3f / 4f
private const val RATIO_16_9 = 9f / 16f
private const val FOCUS_RING_MS = 900L
private const val FLASH_MS = 120
private const val FOCUS_RING_HALF_PX = 64
private const val COUNTDOWN_SP = 72
private const val ZOOM_MATCH = 0.05f

@Composable
fun CameraScreen(vm: CameraViewModel) {
    val state by vm.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    val previewView =
        remember { PreviewView(context).apply { scaleType = PreviewView.ScaleType.FILL_CENTER } }
    val snackbar = remember { SnackbarHostState() }

    LaunchedEffect(state.bindKey) { vm.bind(owner, previewView) }
    DisposableEffect(owner) { onDispose { vm.detach() } }
    OrientationEffect(vm::setRotation)

    state.message?.let { res ->
        val text = stringResource(res)
        LaunchedEffect(res) {
            snackbar.showSnackbar(text)
            vm.dismissMessage()
        }
    }

    Box(Modifier.fillMaxSize().background(Color.Black)) {
        Column(Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding()) {
            TopBar(state, vm)
            Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                Viewfinder(state, vm, previewView)
            }
            BottomBar(state, vm, onOpenGallery = { state.lastMedia?.let { openMedia(context, it) } })
        }
        SnackbarHost(snackbar, Modifier.align(Alignment.TopCenter).statusBarsPadding())
    }

    if (state.showSettings) {
        SettingsScreen(state.prefs, state.caps, state.settings.lens, vm::updatePrefs) { vm.showSettings(false) }
    }
}

@Composable
private fun Viewfinder(
    state: CameraUiState,
    vm: CameraViewModel,
    previewView: PreviewView,
) {
    val ratio =
        if (state.settings.mode == CaptureMode.VIDEO ||
            state.prefs.aspect == AspectSetting.RATIO_16_9
        ) {
            RATIO_16_9
        } else {
            RATIO_4_3
        }
    var focusTap by remember { mutableStateOf<Offset?>(null) }
    val currentZoom by rememberUpdatedState(state.settings.zoomRatio)

    LaunchedEffect(focusTap) {
        if (focusTap != null) {
            delay(FOCUS_RING_MS)
            focusTap = null
        }
    }

    BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        val width = minOf(maxWidth, maxHeight * ratio)
        Box(
            Modifier
                .width(width)
                .height(width / ratio)
                .pointerInput(Unit) {
                    detectTapGestures(
                        onTap = { offset ->
                            focusTap = offset
                            vm.onViewfinderTap(offset.x, offset.y)
                        },
                        onLongPress = { offset ->
                            focusTap = offset
                            vm.onViewfinderLongPress(offset.x, offset.y)
                        },
                    )
                }.pointerInput(Unit) {
                    detectTransformGestures { _, _, zoom, _ -> if (zoom != 1f) vm.setZoom(currentZoom * zoom) }
                },
        ) {
            AndroidView(factory = { previewView }, modifier = Modifier.fillMaxSize())
            GridOverlay(state.prefs.grid, Modifier.fillMaxSize())
            LevelOverlay(state.prefs.levelEnabled, Modifier.fillMaxSize())
            focusTap?.let {
                FocusRing(
                    Modifier.offset {
                        IntOffset(
                            it.x.toInt() - FOCUS_RING_HALF_PX,
                            it.y.toInt() - FOCUS_RING_HALF_PX,
                        )
                    },
                )
            }
            ShotFlash(state.shots)
            ZoomChips(state, vm, Modifier.align(Alignment.BottomCenter).padding(bottom = 8.dp))
            if (state.settings.mode == CaptureMode.PRO) {
                ProReadout(state, Modifier.align(Alignment.TopStart).padding(8.dp))
            }
            state.countdown?.let { CountdownBadge(it, Modifier.align(Alignment.Center)) }
        }
    }
}

@Composable
private fun ShotFlash(shots: Int) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(shots) {
        if (shots > 0) {
            visible = true
            delay(FLASH_MS.toLong())
            visible = false
        }
    }
    if (visible) Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.6f)))
}

@Composable
private fun ZoomChips(
    state: CameraUiState,
    vm: CameraViewModel,
    modifier: Modifier = Modifier,
) {
    val caps = state.caps
    val stops = ProMath.zoomStops(caps.zoomMin, caps.zoomMax)
    if (stops.size < 2) return
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        stops.forEach { stop ->
            val selected = abs(state.settings.zoomRatio - stop) < ZOOM_MATCH
            ChipButton(ProMath.zoomLabel(stop), selected, { vm.setZoom(stop) })
        }
    }
}

@Composable
private fun ProReadout(
    state: CameraUiState,
    modifier: Modifier = Modifier,
) {
    val s = state.settings
    val auto = stringResource(R.string.auto)
    val iso = if (s.manualExposure) "${s.iso}" else auto
    val shutter = if (s.manualExposure) ProMath.shutterLabel(s.shutterNs) else auto
    Readout("ISO $iso  $shutter  EV ${ProMath.evLabel(s.evIndex, state.caps.evStep)}", modifier)
}

@Composable
private fun CountdownBadge(
    seconds: Int,
    modifier: Modifier = Modifier,
) {
    Text(
        text = "$seconds",
        color = Color.White,
        fontSize = COUNTDOWN_SP.sp,
        modifier = modifier,
    )
}

private fun openMedia(
    context: Context,
    uri: Uri,
) {
    val intent =
        Intent(Intent.ACTION_VIEW)
            .setDataAndType(uri, context.contentResolver.getType(uri))
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    try {
        context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        // No gallery app installed; nothing to open.
    }
}
