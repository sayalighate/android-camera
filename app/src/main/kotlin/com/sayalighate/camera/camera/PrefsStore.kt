package com.sayalighate.camera.camera

import android.content.Context
import android.content.SharedPreferences
import com.sayalighate.camera.model.AppPrefs
import com.sayalighate.camera.model.SavePath

class PrefsStore(
    context: Context,
) {
    private val prefs = context.applicationContext.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    fun load(): AppPrefs {
        val d = AppPrefs()
        return AppPrefs(
            photoFormat = prefs.enum(KEY_FORMAT, d.photoFormat),
            maxResolution = prefs.getBoolean(KEY_MAX_RES, d.maxResolution),
            aspect = prefs.enum(KEY_ASPECT, d.aspect),
            videoQuality = prefs.enum(KEY_QUALITY, d.videoQuality),
            grid = prefs.enum(KEY_GRID, d.grid),
            levelEnabled = prefs.getBoolean(KEY_LEVEL, d.levelEnabled),
            volumeKey = prefs.enum(KEY_VOLUME, d.volumeKey),
            burstOnHold = prefs.getBoolean(KEY_BURST, d.burstOnHold),
            shutterSound = prefs.getBoolean(KEY_SOUND, d.shutterSound),
            mirrorFront = prefs.getBoolean(KEY_MIRROR, d.mirrorFront),
            saveRoot = prefs.enum(KEY_ROOT, d.saveRoot),
            saveFolder = SavePath.sanitize(prefs.getString(KEY_FOLDER, null) ?: d.saveFolder),
        )
    }

    fun save(value: AppPrefs) {
        prefs
            .edit()
            .putString(KEY_FORMAT, value.photoFormat.name)
            .putBoolean(KEY_MAX_RES, value.maxResolution)
            .putString(KEY_ASPECT, value.aspect.name)
            .putString(KEY_QUALITY, value.videoQuality.name)
            .putString(KEY_GRID, value.grid.name)
            .putBoolean(KEY_LEVEL, value.levelEnabled)
            .putString(KEY_VOLUME, value.volumeKey.name)
            .putBoolean(KEY_BURST, value.burstOnHold)
            .putBoolean(KEY_SOUND, value.shutterSound)
            .putBoolean(KEY_MIRROR, value.mirrorFront)
            .putString(KEY_ROOT, value.saveRoot.name)
            .putString(KEY_FOLDER, SavePath.sanitize(value.saveFolder))
            .apply()
    }

    private inline fun <reified T : Enum<T>> SharedPreferences.enum(
        key: String,
        default: T,
    ): T = getString(key, null)?.let { name -> enumValues<T>().firstOrNull { it.name == name } } ?: default

    private companion object {
        const val FILE = "lumen_prefs"
        const val KEY_FORMAT = "photo_format"
        const val KEY_MAX_RES = "max_resolution"
        const val KEY_ASPECT = "aspect"
        const val KEY_QUALITY = "video_quality"
        const val KEY_GRID = "grid"
        const val KEY_LEVEL = "level"
        const val KEY_VOLUME = "volume_key"
        const val KEY_BURST = "burst_on_hold"
        const val KEY_SOUND = "shutter_sound"
        const val KEY_MIRROR = "mirror_front"
        const val KEY_ROOT = "save_root"
        const val KEY_FOLDER = "save_folder"
    }
}
