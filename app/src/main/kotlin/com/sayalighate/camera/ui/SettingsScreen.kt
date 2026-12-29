package com.sayalighate.camera.ui

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.sayalighate.camera.R
import com.sayalighate.camera.model.AppPrefs
import com.sayalighate.camera.model.AspectSetting
import com.sayalighate.camera.model.CameraCaps
import com.sayalighate.camera.model.CameraReport
import com.sayalighate.camera.model.GridType
import com.sayalighate.camera.model.Lens
import com.sayalighate.camera.model.PhotoFormat
import com.sayalighate.camera.model.SavePath
import com.sayalighate.camera.model.SaveRoot
import com.sayalighate.camera.model.VideoQuality
import com.sayalighate.camera.model.VolumeKeyAction

/** Full-screen settings grouped by task. Changes apply immediately. */
@Composable
fun SettingsScreen(
    prefs: AppPrefs,
    caps: CameraCaps,
    lens: Lens,
    onChange: ((AppPrefs) -> AppPrefs) -> Unit,
    onDismiss: () -> Unit,
) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Column(Modifier.fillMaxSize().background(Color(SCREEN_BACKGROUND)).statusBarsPadding()) {
            Row(Modifier.fillMaxWidth().padding(4.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onDismiss) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.cd_back), tint = Color.White)
                }
                Text(
                    stringResource(R.string.settings_title),
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(start = 4.dp),
                )
            }
            Column(
                Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(20.dp),
            ) {
                PhotoSection(prefs, caps, onChange)
                VideoSection(prefs, onChange)
                CaptureSection(prefs, onChange)
                SaveSection(prefs, onChange)
                DisplaySection(prefs, onChange)
                InfoSection(caps, lens)
            }
        }
    }
}

@Composable
private fun PhotoSection(
    prefs: AppPrefs,
    caps: CameraCaps,
    onChange: ((AppPrefs) -> AppPrefs) -> Unit,
) {
    Section(stringResource(R.string.section_photo)) {
        val formats = PhotoFormat.entries.filter { it in caps.outputFormats }
        OptionRow(
            stringResource(R.string.settings_format),
            formats,
            prefs.photoFormat,
            { stringResource(it.label()) },
        ) {
            onChange { p -> p.copy(photoFormat = it) }
        }
        Hint(stringResource(R.string.settings_format_hint))
        OptionRow(stringResource(R.string.settings_aspect), AspectSetting.entries, prefs.aspect, {
            stringResource(it.label())
        }) {
            onChange { p -> p.copy(aspect = it) }
        }
        SwitchRow(stringResource(R.string.settings_max_resolution), prefs.maxResolution) {
            onChange { p -> p.copy(maxResolution = it) }
        }
        Hint(stringResource(R.string.settings_max_resolution_hint))
        SwitchRow(stringResource(R.string.settings_mirror), prefs.mirrorFront) {
            onChange { p ->
                p.copy(mirrorFront = it)
            }
        }
    }
}

@Composable
private fun VideoSection(
    prefs: AppPrefs,
    onChange: ((AppPrefs) -> AppPrefs) -> Unit,
) {
    Section(stringResource(R.string.section_video)) {
        OptionRow(
            stringResource(R.string.settings_video_quality),
            VideoQuality.entries,
            prefs.videoQuality,
            { stringResource(it.label()) },
        ) { onChange { p -> p.copy(videoQuality = it) } }
    }
}

@Composable
private fun CaptureSection(
    prefs: AppPrefs,
    onChange: ((AppPrefs) -> AppPrefs) -> Unit,
) {
    Section(stringResource(R.string.section_capture)) {
        OptionRow(stringResource(R.string.settings_volume_keys), VolumeKeyAction.entries, prefs.volumeKey, {
            stringResource(it.label())
        }) {
            onChange { p -> p.copy(volumeKey = it) }
        }
        SwitchRow(stringResource(R.string.settings_burst), prefs.burstOnHold) {
            onChange { p ->
                p.copy(burstOnHold = it)
            }
        }
        SwitchRow(stringResource(R.string.settings_sound), prefs.shutterSound) {
            onChange { p ->
                p.copy(shutterSound = it)
            }
        }
    }
}

@Composable
private fun SaveSection(
    prefs: AppPrefs,
    onChange: ((AppPrefs) -> AppPrefs) -> Unit,
) {
    var folder by remember { mutableStateOf(prefs.saveFolder) }
    Section(stringResource(R.string.section_save)) {
        OptionRow(stringResource(R.string.settings_location), SaveRoot.entries, prefs.saveRoot, {
            stringResource(it.label())
        }) {
            onChange { p -> p.copy(saveRoot = it) }
        }
        OutlinedTextField(
            value = folder,
            onValueChange = {
                folder = it.take(SavePath.MAX_LENGTH)
                onChange { p -> p.copy(saveFolder = SavePath.sanitize(folder)) }
            },
            label = { Text(stringResource(R.string.settings_folder)) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            modifier = Modifier.fillMaxWidth(),
        )
        Hint(stringResource(R.string.settings_folder_hint))
    }
}

@Composable
private fun DisplaySection(
    prefs: AppPrefs,
    onChange: ((AppPrefs) -> AppPrefs) -> Unit,
) {
    Section(stringResource(R.string.section_display)) {
        OptionRow(
            stringResource(R.string.settings_grid),
            GridType.entries,
            prefs.grid,
            { stringResource(it.label()) },
        ) {
            onChange { p -> p.copy(grid = it) }
        }
        SwitchRow(stringResource(R.string.settings_level), prefs.levelEnabled) {
            onChange { p ->
                p.copy(levelEnabled = it)
            }
        }
    }
}

@Composable
private fun InfoSection(
    caps: CameraCaps,
    lens: Lens,
) {
    val clipboard = LocalClipboardManager.current
    val report = remember(caps, lens) { CameraReport.text(caps, lens, deviceLine()) }
    Section(stringResource(R.string.section_info)) {
        Text(report, color = Color.White.copy(alpha = 0.75f), fontFamily = FontFamily.Monospace, fontSize = 11.sp)
        ChipButton(stringResource(R.string.info_copy), false, { clipboard.setText(AnnotatedString(report)) })
        Hint(stringResource(R.string.info_hint))
    }
}

private fun deviceLine(): String =
    "${Build.MANUFACTURER} ${Build.MODEL}, Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT})"

@Composable
private fun Section(
    title: String,
    content: @Composable () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(title, color = Amber, fontWeight = FontWeight.SemiBold)
        content()
    }
}

@Composable
private fun Hint(text: String) {
    Text(text, color = Color.White.copy(alpha = 0.55f))
}

@Composable
private fun <T> OptionRow(
    title: String,
    options: List<T>,
    selected: T,
    label: @Composable (T) -> String,
    onSelect: (T) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(title, color = Color.White)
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
        Text(title, color = Color.White, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

private const val SCREEN_BACKGROUND = 0xFF0B0B0B
