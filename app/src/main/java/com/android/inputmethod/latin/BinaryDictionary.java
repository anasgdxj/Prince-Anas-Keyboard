package com.android.inputmethod.latin;

/**
 * Exact JNI binding class matching register_BinaryDictionary in libjni_latinime_pt2_new.so.
 */
public final class BinaryDictionary {
    public static final int MAX_WORD_LENGTH = 48;
    public static final int MAX_WORDS = 18;
    public static final int MAX_ALTERNATIVES = 16;
    public static final int TYPED_LETTER_MULTIPLIER = 2;
    public static final int FULL_WORD_SCORE_MULTIPLIER = 2;

    private static final boolean NATIVE_LOADED;
    private static final String LOAD_ERROR;

    static {
        boolean loaded = false;
        String error = null;
        try {
            System.loadLibrary("jni_latinime_pt2_new");
            loaded = true;
        } catch (UnsatisfiedLinkError e) {
            error = e.getMessage();
        }
        NATIVE_LOADED = loaded;
        LOAD_ERROR = error;
    }

    public static boolean isNativeLibraryLoaded() {
        return NATIVE_LOADED;
    }

    public static String getNativeLoadError() {
        return LOAD_ERROR;
    }

    private int mNativeDict;

    public BinaryDictionary(
            String sourceDir,
            long dictOffset,
            long dictSize
    ) {
        if (NATIVE_LOADED) {
            mNativeDict = openNative(
                    sourceDir,
                    dictOffset,
                    dictSize,
                    TYPED_LETTER_MULTIPLIER,
                    FULL_WORD_SCORE_MULTIPLIER,
                    MAX_WORD_LENGTH,
                    MAX_WORDS,
                    MAX_ALTERNATIVES
            );
        }
    }

    public boolean isOpen() {
        return mNativeDict != 0;
    }

    public int getSuggestions(
            ProximityInfo proximityInfo,
            int[] xCoordinates,
            int[] yCoordinates,
            int[] inputCodes,
            int codesSize,
            int flags,
            char[] outputChars,
            int[] frequencies
    ) {
        if (mNativeDict == 0 || proximityInfo == null || proximityInfo.getNativeProximityInfo() == 0) {
            return 0;
        }
        return getSuggestionsNative(
                mNativeDict,
                proximityInfo.getNativeProximityInfo(),
                xCoordinates,
                yCoordinates,
                inputCodes,
                codesSize,
                flags,
                outputChars,
                frequencies
        );
    }

    public int getBigrams(
            char[] prevWord,
            int prevWordLength,
            int[] nextLetters,
            int nextLettersSize,
            char[] outputChars,
            int[] frequencies
    ) {
        if (mNativeDict == 0) {
            return 0;
        }
        return getBigramsNative(
                mNativeDict,
                prevWord,
                prevWordLength,
                nextLetters,
                nextLettersSize,
                outputChars,
                frequencies,
                MAX_WORD_LENGTH,
                MAX_WORDS,
                MAX_ALTERNATIVES
        );
    }

    public boolean isValidWord(char[] word, int length) {
        if (mNativeDict == 0) {
            return false;
        }
        return isValidWordNative(mNativeDict, word, length);
    }

    public synchronized void close() {
        if (mNativeDict != 0 && NATIVE_LOADED) {
            closeNative(mNativeDict);
            mNativeDict = 0;
        }
    }

    @Override
    protected void finalize() throws Throwable {
        try {
            close();
        } finally {
            super.finalize();
        }
    }

    private native int openNative(
            String sourceDir,
            long dictOffset,
            long dictSize,
            int typedLetterMultiplier,
            int fullWordMultiplier,
            int maxWordLength,
            int maxWords,
            int maxAlternatives
    );

    private native void closeNative(int dict);

    private native int getSuggestionsNative(
            int dict,
            int proximityInfo,
            int[] xCoordinatesArray,
            int[] yCoordinatesArray,
            int[] inputArray,
            int arraySize,
            int flags,
            char[] outputArray,
            int[] frequencyArray
    );

    private native boolean isValidWordNative(int dict, char[] wordArray, int wordLength);

    private native int getBigramsNative(
            int dict,
            char[] prevWordArray,
            int prevWordLength,
            int[] inputArray,
            int inputArraySize,
            char[] outputArray,
            int[] frequencyArray,
            int maxWordLength,
            int maxBigrams,
            int maxAlternatives
    );
}
