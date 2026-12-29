package com.sayalighate.camera.model

/** Builds MediaStore folder paths from user input. */
object SavePath {
    const val DEFAULT_FOLDER = "Lumen"
    const val MAX_LENGTH = 40

    /** Keeps letters, digits, space, dash and underscore so the name is a single safe folder. */
    fun sanitize(input: String): String =
        input
            .filter { it.isLetterOrDigit() || it == ' ' || it == '-' || it == '_' }
            .trim()
            .take(MAX_LENGTH)
            .trim()
            .ifEmpty { DEFAULT_FOLDER }

    fun photoPath(
        root: SaveRoot,
        folder: String,
    ): String = "${root.photoDir}/${sanitize(folder)}"

    fun videoPath(
        root: SaveRoot,
        folder: String,
    ): String = "${root.videoDir}/${sanitize(folder)}"
}
