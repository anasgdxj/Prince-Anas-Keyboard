package com.anasgdxj.princekeyboard.engine

/**
 * Loads the original LatinIME dictionary engine packaged by the native CMake target.
 *
 * The library performs JNI registration in JNI_OnLoad against the compatibility
 * classes in com.android.inputmethod.latin. Keep this loader in the app class
 * loader and do not rename those registration classes without changing JNI.
 */
internal object LegacyLatinImeNative {
    @Volatile
    private var loaded = false

    @Synchronized
    fun ensureLoaded() {
        if (loaded) return
        System.loadLibrary("jni_latinime_pt2_new")
        loaded = true
    }
}
