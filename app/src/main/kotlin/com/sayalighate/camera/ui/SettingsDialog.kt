package com.sayalighate.camera.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.sayalighate.camera.R
import com.sayalighate.camera.model.AppPrefs
import com.sayalighate.camera.model.AspectSetting
import com.sayalighate.camera.model.GridType
import com.sayalighate.camera.model.VideoQuality

@Composable
fun SettingsDialog(
    prefs: AppPrefs,
    ultraHdrAvailable: Boolean,
    onChange: ((AppPrefs) -> AppPrefs) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.settings_title)) },
        confirmButton = { TextButton(onDismiss) { Text(stringResource(R.string.done)) } },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OptionRow(
                    stringResource(R.string.settings_grid),
                    GridType.entries,
                    prefs.grid,
                    { stringResource(it.label()) },
                ) {
                    onChange { p -> p.copy(grid = it) }
                }
                OptionRow(stringResource(R.string.settings_aspect), AspectSetting.entries, prefs.aspect, {
                    stringResource(it.label())
                }) {
                    onChange { p -> p.copy(aspect = it) }
                }
                OptionRow(
                    stringResource(R.string.settings_video_quality),
                    VideoQuality.entries,
                    prefs.videoQuality,
                    { stringResource(it.label()) },
                ) { onChange { p -> p.copy(videoQuality = it) } }
                SwitchRow(stringResource(R.string.settings_level), prefs.levelEnabled) {
                    onChange { p ->
                        p.copy(levelEnabled = it)
                    }
                }
                SwitchRow(stringResource(R.string.settings_volume), prefs.volumeShutter) {
                    onChange { p ->
                        p.copy(volumeShutter = it)
                    }
                }
                if (ultraHdrAvailable) {
                    SwitchRow(stringResource(R.string.settings_ultra_hdr), prefs.ultraHdr) {
                        onChange { p ->
                            p.copy(ultraHdr = it)
                        }
                    }
                }
            }
        },
    )
}

@Composable
private fun <T> OptionRow(
    title: String,
    options: List<T>,
    selected: T,
    label: @Composable (T) -> String,
    onSelect: (T) -> Unit,
) {
    Column {
        Text(title)
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(options) { option -> ChipButton(label(option), option == selected, { onSelect(option) }) }
        }
    }
}

@Composable
private fun SwitchRow(
    title: String,
    checked: Boolean,
    onChange: (Boolean) -> Unit,
) {
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(title)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}
