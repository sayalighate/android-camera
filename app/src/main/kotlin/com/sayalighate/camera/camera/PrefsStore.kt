package com.sayalighate.camera.camera

import android.content.Context
import android.content.SharedPreferences
import com.sayalighate.camera.model.AppPrefs

class PrefsStore(
    context: Context,
) {
    private val prefs = context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    fun load(): AppPrefs {
        val defaults = AppPrefs()
        return AppPrefs(
            grid = prefs.enum(KEY_GRID, defaults.grid),
            levelEnabled = prefs.getBoolean(KEY_LEVEL, defaults.levelEnabled),
            volumeShutter = prefs.getBoolean(KEY_VOLUME, defaults.volumeShutter),
            ultraHdr = prefs.getBoolean(KEY_ULTRA_HDR, defaults.ultraHdr),
            aspect = prefs.enum(KEY_ASPECT, defaults.aspect),
            videoQuality = prefs.enum(KEY_QUALITY, defaults.videoQuality),
        )
    }

    fun save(value: AppPrefs) {
        prefs
            .edit()
            .putString(KEY_GRID, value.grid.name)
            .putBoolean(KEY_LEVEL, value.levelEnabled)
            .putBoolean(KEY_VOLUME, value.volumeShutter)
            .putBoolean(KEY_ULTRA_HDR, value.ultraHdr)
            .putString(KEY_ASPECT, value.aspect.name)
            .putString(KEY_QUALITY, value.videoQuality.name)
            .apply()
    }

    private inline fun <reified T : Enum<T>> SharedPreferences.enum(
        key: String,
        default: T,
    ): T = getString(key, null)?.let { name -> enumValues<T>().firstOrNull { it.name == name } } ?: default

    private companion object {
        const val FILE = "lumen_prefs"
        const val KEY_GRID = "grid"
        const val KEY_LEVEL = "level"
        const val KEY_VOLUME = "volume_shutter"
        const val KEY_ULTRA_HDR = "ultra_hdr"
        const val KEY_ASPECT = "aspect"
        const val KEY_QUALITY = "video_quality"
    }
}
