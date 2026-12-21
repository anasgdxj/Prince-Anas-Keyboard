# Legacy LatinIME native engine bridge

## Pinned upstream source
The imported native dictionary and proximity engine is based on the 2011
Android Open Source Project LatinIME source mirrored at:
- https://github.com/phuang/LatinIME
- pinned commit `ea575f0e110d829f479805b8aa4b117dc4e349e2`

The five BinaryDictionary descriptors and ProximityInfo descriptors match
the original app's Smali declarations. The ProximityInfo JNI registration
path is adapted to the app's actual `com/android/inputmethod/latin/ProximityInfo`
class. This is a compatible upstream source candidate, not proven to be the
exact proprietary source used to build `libjni_latinime_pt2_new.so`.

## 64-bit adaptation
The 2011 upstream implementation passed pointers through jint, which is
unsafe on ARM64. The app-facing JNI signatures remain unchanged, but each
native object is referenced through a synchronized registry of positive,
monotonically allocated 32-bit IDs. Native pointers remain native pointers.
The registry retains shared ownership across an in-flight call if Java closes
the corresponding handle concurrently.

## Build and tests
- Host CMake test verifies handle uniqueness, removal and in-flight lifetime.
- Android CMake target builds `libjni_latinime_pt2_new.so` for arm64-v8a.
- Static ABI checks follow the original Smali signatures.

Static checks do not replace device tests of typing, dictionary loading,
suggestions, bigrams and word validation.
