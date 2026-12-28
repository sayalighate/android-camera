package com.sayalighate.camera.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.sayalighate.camera.CameraUiState
import com.sayalighate.camera.CameraViewModel
import com.sayalighate.camera.ProTab
import com.sayalighate.camera.R
import com.sayalighate.camera.model.ProMath
import com.sayalighate.camera.model.WhiteBalance
import com.sayalighate.camera.tabs

/** Row of control tabs with a slider or option list for the selected tab. */
@Composable
fun ProPanel(
    state: CameraUiState,
    vm: CameraViewModel,
    modifier: Modifier = Modifier,
) {
    val s = state.settings
    val caps = state.caps
    Column(modifier.fillMaxWidth().background(Panel).padding(vertical = 6.dp)) {
        state.proTab?.let { tab ->
            Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                when (tab) {
                    ProTab.ISO -> IsoControl(state, vm)
                    ProTab.SHUTTER -> ShutterControl(state, vm)
                    ProTab.EV -> EvControl(state, vm)
                    ProTab.WB -> WbControl(state, vm)
                    ProTab.FOCUS -> FocusControl(state, vm)
                }
            }
        }
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
        ) {
            items(s.mode.tabs()) { tab ->
                val value =
                    when (tab) {
                        ProTab.ISO -> if (s.manualExposure) "${s.iso}" else stringResource(R.string.auto)
                        ProTab.SHUTTER ->
                            if (s.manualExposure) {
                                ProMath.shutterLabel(
                                    s.shutterNs,
                                )
                            } else {
                                stringResource(R.string.auto)
                            }
                        ProTab.EV -> ProMath.evLabel(s.evIndex, caps.evStep)
                        ProTab.WB -> stringResource(s.whiteBalance.label())
                        ProTab.FOCUS ->
                            if (s.manualFocus) {
                                ProMath.focusLabel(
                                    s.focusDiopters,
                                )
                            } else {
                                stringResource(R.string.auto)
                            }
                    }
                ChipButton(
                    text = "${stringResource(tab.label())} $value",
                    selected = state.proTab == tab,
                    onClick = { vm.selectTab(tab) },
                )
            }
        }
    }
}

@Composable
private fun UnsupportedNote() {
    Text(stringResource(R.string.pro_unsupported), color = Color.White)
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.IsoControl(
    state: CameraUiState,
    vm: CameraViewModel,
) {
    val caps = state.caps
    if (!caps.manualSensor) return UnsupportedNote()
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
private fun androidx.compose.foundation.layout.RowScope.ShutterControl(
    state: CameraUiState,
    vm: CameraViewModel,
) {
    val caps = state.caps
    if (!caps.manualSensor) return UnsupportedNote()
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
private fun androidx.compose.foundation.layout.RowScope.EvControl(
    state: CameraUiState,
    vm: CameraViewModel,
) {
    val caps = state.caps
    if (caps.evMax == caps.evMin) return Text(stringResource(R.string.ev_unsupported), color = Color.White)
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
        items(state.caps.whiteBalances) { wb: WhiteBalance ->
            ChipButton(stringResource(wb.label()), state.settings.whiteBalance == wb, { vm.setWhiteBalance(wb) })
        }
    }
}

@Composable
private fun androidx.compose.foundation.layout.RowScope.FocusControl(
    state: CameraUiState,
    vm: CameraViewModel,
) {
    val caps = state.caps
    if (!caps.canManualFocus) return Text(stringResource(R.string.focus_unsupported), color = Color.White)
    ChipButton(stringResource(R.string.auto), !state.settings.manualFocus, vm::setAutoFocus)
    Slider(
        value = state.settings.focusDiopters,
        onValueChange = vm::setFocus,
        valueRange = 0f..caps.minFocusDiopters,
        colors = SliderDefaults.colors(thumbColor = Amber, activeTrackColor = Amber),
        modifier = Modifier.weight(1f).padding(start = 8.dp),
    )
}
