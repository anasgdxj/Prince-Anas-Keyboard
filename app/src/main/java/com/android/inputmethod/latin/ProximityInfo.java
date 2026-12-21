package com.android.inputmethod.latin;

/**
 * Exact JNI binding class matching register_ProximityInfo in libjni_latinime_pt2_new.so.
 */
public final class ProximityInfo {
    private static final boolean NATIVE_LOADED = BinaryDictionary.isNativeLibraryLoaded();
    private int mNativeProximityInfo;

    public ProximityInfo(
            int maxProximityCharsSize,
            int displayWidth,
            int displayHeight,
            int gridWidth,
            int gridHeight,
            int[] proximityCharsArray,
            int keyCount,
            int[] keyXCoordinateArray,
            int[] keyYCoordinateArray,
            int[] keyWidthArray,
            int[] keyHeightArray,
            int[] keyCharCodeArray,
            float[] sweetSpotCenterXArray,
            float[] sweetSpotCenterYArray,
            float[] sweetSpotRadiusArray
    ) {
        if (NATIVE_LOADED) {
            mNativeProximityInfo = setProximityInfoNative(
                    maxProximityCharsSize,
                    displayWidth,
                    displayHeight,
                    gridWidth,
                    gridHeight,
                    proximityCharsArray,
                    keyCount,
                    keyXCoordinateArray,
                    keyYCoordinateArray,
                    keyWidthArray,
                    keyHeightArray,
                    keyCharCodeArray,
                    sweetSpotCenterXArray,
                    sweetSpotCenterYArray,
                    sweetSpotRadiusArray
            );
        }
    }

    public int getNativeProximityInfo() {
        return mNativeProximityInfo;
    }

    public synchronized void close() {
        if (mNativeProximityInfo != 0 && NATIVE_LOADED) {
            releaseProximityInfoNative(mNativeProximityInfo);
            mNativeProximityInfo = 0;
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

    private native int setProximityInfoNative(
            int maxProximityCharsSize,
            int displayWidth,
            int displayHeight,
            int gridWidth,
            int gridHeight,
            int[] proximityCharsArray,
            int keyCount,
            int[] keyXCoordinateArray,
            int[] keyYCoordinateArray,
            int[] keyWidthArray,
            int[] keyHeightArray,
            int[] keyCharCodeArray,
            float[] sweetSpotCenterXArray,
            float[] sweetSpotCenterYArray,
            float[] sweetSpotRadiusArray
    );

    private native void releaseProximityInfoNative(int proximityInfo);
}
