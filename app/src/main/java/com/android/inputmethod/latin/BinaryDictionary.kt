package com.android.inputmethod.latin

import com.anasgdxj.princekeyboard.engine.LegacyLatinImeNative

/**
 * JNI compatibility surface for the original AOSP LatinIME binary dictionary engine.
 *
 * The native library registers these instance methods from JNI_OnLoad. Keep the
 * method names and parameter order in sync with the native registration table.
 */
class BinaryDictionary {
    init {
        LegacyLatinImeNative.ensureLoaded()
    }

    external fun openNative(
        sourceDir: String,
        dictOffset: Long,
        dictSize: Long,
        typedLetterMultiplier: Int,
        fullWordMultiplier: Int,
        maxWordLength: Int,
        maxWords: Int,
        maxAlternatives: Int
    ): Int

    external fun closeNative(dictionaryHandle: Int)

    external fun getSuggestionsNative(
        dictionaryHandle: Int,
        proximityInfoHandle: Int,
        xCoordinates: IntArray,
        yCoordinates: IntArray,
        inputCodes: IntArray,
        arraySize: Int,
        flags: Int,
        outputChars: CharArray,
        frequencies: IntArray
    ): Int

    external fun isValidWordNative(
        dictionaryHandle: Int,
        word: CharArray,
        wordLength: Int
    ): Boolean

    external fun getBigramsNative(
        dictionaryHandle: Int,
        previousWord: CharArray,
        previousWordLength: Int,
        inputCodes: IntArray,
        inputArraySize: Int,
        outputChars: CharArray,
        frequencies: IntArray,
        maxWordLength: Int,
        maxBigrams: Int,
        maxAlternatives: Int
    ): Int
}
