package com.sayalighate.camera.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.sayalighate.camera.CameraUiState
import com.sayalighate.camera.CameraViewModel
import com.sayalighate.camera.ProTab
import com.sayalighate.camera.R
import com.sayalighate.camera.model.Extension
import com.sayalighate.camera.model.ProMath
import com.sayalighate.camera.tabs

/** Row of control tabs with a slider or option list for the selected tab. */
@Composable
fun ProPanel(
    state: CameraUiState,
    vm: CameraViewModel,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp))
            .background(Panel)
            .padding(vertical = 8.dp),
    ) {
        state.proTab?.let { tab ->
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 12.dp).padding(bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                when (tab) {
                    ProTab.ISO -> IsoControl(state, vm)
                    ProTab.SHUTTER -> ShutterControl(state, vm)
                    ProTab.EV -> EvControl(state, vm)
                    ProTab.WB -> WbControl(state, vm)
                    ProTab.FOCUS -> FocusControl(state, vm)
                    ProTab.ENHANCE -> EnhanceControl(state, vm)
                    ProTab.COLOR -> ColorControl(state, vm)
                    ProTab.LOCK -> LockControl(state, vm)
                }
            }
        }
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
        ) {
            items(state.settings.mode.tabs()) { tab ->
                ChipButton(
                    text = "${stringResource(tab.label())} ${tabValue(tab, state)}",
                    selected = state.proTab == tab,
                    onClick = { vm.selectTab(tab) },
                )
            }
        }
    }
}

@Composable
private fun tabValue(
    tab: ProTab,
    state: CameraUiState,
): String {
    val s = state.settings
    val auto = stringResource(R.string.auto)
    return when (tab) {
        ProTab.ISO -> if (s.manualExposure) "${s.iso}" else auto
        ProTab.SHUTTER -> if (s.manualExposure) ProMath.shutterLabel(s.shutterNs) else auto
        ProTab.EV -> ProMath.evLabel(s.evIndex, state.caps.evStep)
        ProTab.WB -> stringResource(s.whiteBalance.label())
        ProTab.FOCUS -> if (s.manualFocus) ProMath.focusLabel(s.focusDiopters) else auto
        ProTab.ENHANCE -> stringResource(if (state.rawActive) R.string.enhance_off else s.extension.label())
        ProTab.COLOR -> stringResource(s.colorMode.label())
        ProTab.LOCK -> stringResource(if (s.anyLock) R.string.on else R.string.off)
    }
}

@Composable
private fun Note(text: String) {
    Text(text, color = Color.White.copy(alpha = 0.8f))
}

@Composable
private fun RowScope.IsoControl(
    state: CameraUiState,
    vm: CameraViewModel,
) {
    val caps = state.caps
    if (!caps.manualSensor) return Note(stringResource(R.string.pro_unsupported))
    val stops = ProMath.isoStops(caps.isoMin, caps.isoMax)
    ChipButton(stringResource(R.string.auto), !state.settings.manualExposure, vm::setAutoExposure)
    StopSlider(
        count = stops.size,
        index = ProMath.nearestIso(stops, state.settings.iso),
        onIndexChange = { vm.setIso(stops[it]) },
        modifier = Modifier.weight(1f).padding(start = 8.dp),
    )
}

@Composable
private fun RowScope.ShutterControl(
    state: CameraUiState,
    vm: CameraViewModel,
) {
    val caps = state.caps
    if (!caps.manualSensor) return Note(stringResource(R.string.pro_unsupported))
    val stops = ProMath.shutterStops(caps.shutterMinNs, caps.shutterMaxNs)
    ChipButton(stringResource(R.string.auto), !state.settings.manualExposure, vm::setAutoExposure)
    StopSlider(
        count = stops.size,
        index = ProMath.nearestIndex(stops, state.settings.shutterNs),
        onIndexChange = { vm.setShutter(stops[it]) },
        modifier = Modifier.weight(1f).padding(start = 8.dp),
    )
}

@Composable
private fun RowScope.EvControl(
    state: CameraUiState,
    vm: CameraViewModel,
) {
    val caps = state.caps
    if (caps.evMax == caps.evMin) return Note(stringResource(R.string.ev_unsupported))
    StopSlider(
        count = caps.evMax - caps.evMin + 1,
        index = state.settings.evIndex - caps.evMin,
        onIndexChange = { vm.setEv(it + caps.evMin) },
        enabled = !state.settings.manualExposure,
        modifier = Modifier.weight(1f),
    )
}

@Composable
private fun WbControl(
    state: CameraUiState,
    vm: CameraViewModel,
) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(state.caps.whiteBalances) { wb ->
            ChipButton(stringResource(wb.label()), state.settings.whiteBalance == wb, { vm.setWhiteBalance(wb) })
        }
    }
}

@Composable
private fun RowScope.FocusControl(
    state: CameraUiState,
    vm: CameraViewModel,
) {
    val caps = state.caps
    if (!caps.canManualFocus) return Note(stringResource(R.string.focus_unsupported))
    ChipButton(stringResource(R.string.auto), !state.settings.manualFocus, vm::setAutoFocus)
    Slider(
        value = state.settings.focusDiopters,
        onValueChange = vm::setFocus,
        valueRange = 0f..caps.minFocusDiopters,
        colors = SliderDefaults.colors(thumbColor = Amber, activeTrackColor = Amber),
        modifier = Modifier.weight(1f).padding(start = 8.dp),
    )
}

@Composable
private fun EnhanceControl(
    state: CameraUiState,
    vm: CameraViewModel,
) {
    val available = state.caps.extensions
    when {
        state.rawActive -> Note(stringResource(R.string.enhance_raw_note))
        available.isEmpty() -> Note(stringResource(R.string.enhance_unsupported))
        else ->
            Column {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(listOf(Extension.NONE) + Extension.entries.filter { it in available }) { ext ->
                        ChipButton(
                            stringResource(ext.label()),
                            state.settings.extension == ext,
                            { vm.setExtension(ext) },
                        )
                    }
                }
                Text(
                    stringResource(R.string.enhance_hint),
                    color = Color.White.copy(alpha = 0.6f),
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
    }
}

@Composable
private fun ColorControl(
    state: CameraUiState,
    vm: CameraViewModel,
) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        items(state.caps.colorModes) { mode ->
            ChipButton(stringResource(mode.label()), state.settings.colorMode == mode, { vm.setColorMode(mode) })
        }
    }
}

@Composable
private fun LockControl(
    state: CameraUiState,
    vm: CameraViewModel,
) {
    val s = state.settings
    Column {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (state.caps.aeLock) ChipButton(stringResource(R.string.lock_ae), s.aeLock, vm::toggleAeLock)
            if (state.caps.awbLock) ChipButton(stringResource(R.string.lock_awb), s.awbLock, vm::toggleAwbLock)
            ChipButton(stringResource(R.string.lock_focus), s.focusLock, vm::toggleFocusLock)
        }
        Text(
            stringResource(R.string.lock_hint),
            color = Color.White.copy(alpha = 0.6f),
            modifier = Modifier.padding(top = 6.dp),
        )
    }
}
