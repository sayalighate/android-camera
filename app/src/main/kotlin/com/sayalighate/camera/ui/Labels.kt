package com.sayalighate.camera.ui

import androidx.annotation.StringRes
import com.sayalighate.camera.ProTab
import com.sayalighate.camera.R
import com.sayalighate.camera.model.AspectSetting
import com.sayalighate.camera.model.CaptureMode
import com.sayalighate.camera.model.ColorMode
import com.sayalighate.camera.model.Extension
import com.sayalighate.camera.model.FlashSetting
import com.sayalighate.camera.model.GridType
import com.sayalighate.camera.model.PhotoFormat
import com.sayalighate.camera.model.PresetId
import com.sayalighate.camera.model.SaveRoot
import com.sayalighate.camera.model.TimerSetting
import com.sayalighate.camera.model.VideoQuality
import com.sayalighate.camera.model.VolumeKeyAction
import com.sayalighate.camera.model.WhiteBalance

@StringRes
fun CaptureMode.label(): Int =
    when (this) {
        CaptureMode.VIDEO -> R.string.mode_video
        CaptureMode.PHOTO -> R.string.mode_photo
        CaptureMode.PRO -> R.string.mode_pro
    }

@StringRes
fun FlashSetting.label(): Int =
    when (this) {
        FlashSetting.OFF -> R.string.flash_off
        FlashSetting.AUTO -> R.string.flash_auto
        FlashSetting.ON -> R.string.flash_on
    }

@StringRes
fun TimerSetting.label(): Int =
    when (this) {
        TimerSetting.OFF -> R.string.timer_off
        TimerSetting.THREE -> R.string.timer_3
        TimerSetting.TEN -> R.string.timer_10
    }

@StringRes
fun GridType.label(): Int =
    when (this) {
        GridType.OFF -> R.string.grid_off
        GridType.THIRDS -> R.string.grid_thirds
        GridType.GOLDEN -> R.string.grid_golden
    }

@StringRes
fun AspectSetting.label(): Int =
    when (this) {
        AspectSetting.RATIO_4_3 -> R.string.aspect_4_3
        AspectSetting.RATIO_16_9 -> R.string.aspect_16_9
    }

@StringRes
fun VideoQuality.label(): Int =
    when (this) {
        VideoQuality.AUTO -> R.string.quality_auto
        VideoQuality.HD -> R.string.quality_hd
        VideoQuality.FHD -> R.string.quality_fhd
        VideoQuality.UHD -> R.string.quality_uhd
    }

@StringRes
fun ProTab.label(): Int =
    when (this) {
        ProTab.ISO -> R.string.tab_iso
        ProTab.SHUTTER -> R.string.tab_shutter
        ProTab.EV -> R.string.tab_ev
        ProTab.WB -> R.string.tab_wb
        ProTab.FOCUS -> R.string.tab_focus
        ProTab.ENHANCE -> R.string.tab_enhance
        ProTab.COLOR -> R.string.tab_color
        ProTab.LOCK -> R.string.tab_lock
    }

@StringRes
fun WhiteBalance.label(): Int =
    when (this) {
        WhiteBalance.AUTO -> R.string.wb_auto
        WhiteBalance.INCANDESCENT -> R.string.wb_incandescent
        WhiteBalance.FLUORESCENT -> R.string.wb_fluorescent
        WhiteBalance.WARM_FLUORESCENT -> R.string.wb_warm_fluorescent
        WhiteBalance.DAYLIGHT -> R.string.wb_daylight
        WhiteBalance.CLOUDY -> R.string.wb_cloudy
        WhiteBalance.TWILIGHT -> R.string.wb_twilight
        WhiteBalance.SHADE -> R.string.wb_shade
    }

@StringRes
fun PresetId.label(): Int =
    when (this) {
        PresetId.AUTO -> R.string.preset_auto
        PresetId.PORTRAIT -> R.string.preset_portrait
        PresetId.LANDSCAPE -> R.string.preset_landscape
        PresetId.NIGHT -> R.string.preset_night
        PresetId.FOOD -> R.string.preset_food
        PresetId.SUNSET -> R.string.preset_sunset
        PresetId.SPORT -> R.string.preset_sport
        PresetId.ASTRO -> R.string.preset_astro
    }

@StringRes
fun Extension.label(): Int =
    when (this) {
        Extension.NONE -> R.string.enhance_off
        Extension.AUTO -> R.string.enhance_auto
        Extension.HDR -> R.string.enhance_hdr
        Extension.NIGHT -> R.string.enhance_night
        Extension.PORTRAIT -> R.string.enhance_portrait
    }

@StringRes
fun ColorMode.label(): Int =
    when (this) {
        ColorMode.STANDARD -> R.string.color_standard
        ColorMode.PUNCH -> R.string.color_punch
        ColorMode.MONO -> R.string.color_mono
        ColorMode.SEPIA -> R.string.color_sepia
        ColorMode.NEGATIVE -> R.string.color_negative
    }

@StringRes
fun PhotoFormat.label(): Int =
    when (this) {
        PhotoFormat.JPEG -> R.string.format_jpeg
        PhotoFormat.ULTRA_HDR -> R.string.format_ultra_hdr
        PhotoFormat.RAW_JPEG -> R.string.format_raw_jpeg
        PhotoFormat.RAW -> R.string.format_raw
    }

@StringRes
fun PhotoFormat.badge(): Int =
    when (this) {
        PhotoFormat.JPEG -> R.string.badge_jpeg
        PhotoFormat.ULTRA_HDR -> R.string.badge_ultra_hdr
        PhotoFormat.RAW_JPEG -> R.string.badge_raw_jpeg
        PhotoFormat.RAW -> R.string.badge_raw
    }

@StringRes
fun VolumeKeyAction.label(): Int =
    when (this) {
        VolumeKeyAction.SHUTTER -> R.string.volume_shutter
        VolumeKeyAction.ZOOM -> R.string.volume_zoom
        VolumeKeyAction.OFF -> R.string.volume_off
    }

@StringRes
fun SaveRoot.label(): Int =
    when (this) {
        SaveRoot.DCIM -> R.string.root_dcim
        SaveRoot.PICTURES -> R.string.root_pictures
    }
