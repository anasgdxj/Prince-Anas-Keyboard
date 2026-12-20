package com.android.inputmethod.latin

import com.anasgdxj.princekeyboard.engine.LegacyLatinImeNative

/**
 * JNI compatibility surface for the original LatinIME proximity model.
 *
 * This class deliberately retains the package and native method signatures
 * expected by the legacy engine's JNI_OnLoad registration code.
 */
class ProximityInfo {
    init {
        LegacyLatinImeNative.ensureLoaded()
    }

    external fun setProximityInfoNative(
        maxProximityCharsSize: Int,
        displayWidth: Int,
        displayHeight: Int,
        gridWidth: Int,
        gridHeight: Int,
        proximityChars: IntArray,
        keyCount: Int,
        keyXCoordinates: IntArray,
        keyYCoordinates: IntArray,
        keyWidths: IntArray,
        keyHeights: IntArray,
        keyCharCodes: IntArray,
        sweetSpotCenterX: FloatArray,
        sweetSpotCenterY: FloatArray,
        sweetSpotRadii: FloatArray
    ): Int

    external fun releaseProximityInfoNative(proximityInfoHandle: Int)
}
