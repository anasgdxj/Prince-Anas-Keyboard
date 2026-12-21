# Native engine ARM64 status

## Original ABI
The original Smali uses 32-bit jint handles for ProximityInfo and
BinaryDictionary. Those signatures remain unchanged. The new JNI adapters
use positive integer IDs in a synchronized registry; they never cast native
pointers to jint.

## Source lineage
The closest public source found is the 2011 AOSP LatinIME native engine
mirrored at phuang/LatinIME, pinned at
`ea575f0e110d829f479805b8aa4b117dc4e349e2`. Its five dictionary JNI
descriptors and proximity method descriptors match the original app. The
ProximityInfo JNI registration path is adapted to the app's original
`com/android/inputmethod/latin/ProximityInfo` class. This is a compatible
upstream source candidate, not proven byte-for-byte identical to the
proprietary `libjni_latinime_pt2_new.so`.

## Build gates
The native directory provides a host CMake test for handle uniqueness,
removal and in-flight lifetime, and an Android NDK CMake target for arm64-v8a.
The workflow builds the library and injects it into the matching APK ABI
directory before alignment and audit. Signing is blocked until the ARM64
library exists and the static JNI/registry checks pass.

A successful static build is not proof of runtime correctness. Typing,
dictionary loading, suggestions, bigrams and word validation still require
testing on a real ARM64 Android device.

## Auxiliary native components
The original package contains 32-bit SandHook and AppCloner libraries.
AppCloner's hook manager catches SandHook initialization failures and falls
back to AndHook; its AppCloner native loader also catches load failures.
These auxiliary components are not part of the LatinIME keyboard engine.
Their behavior on ARM64 is not claimed as preserved or verified.

## Verified in CI (run 50412112884, commit 38d0c06)
- Host ASan/UBSan engine test against the two real LatinIME v1 dictionaries shipped in the app
  (70,509 and 75,405 words): all words valid via `isValidWord`; typed word never echoed;
  neighbour-key typo correction 383/387 and 376/378; bigram lookups run without errors.
  The test found and the branch fixes two upstream memory bugs (see `NOTICE.md`).
- Final APK: ARM64 library ELF64 AArch64, LOAD alignment 16384, resources.arsc / native libs /
  dictionaries stored uncompressed, package `com.anasgdxj.princekeyboard`, v2+v3 signature with
  certificate SHA-256 `0453ac30...1877`.

## Still unverified
- Behaviour on a physical ARM64 phone (typing, layout switching, settings, install/update).
- Equivalence with the proprietary original library beyond the shared symbol set and JNI ABI.
- Bigram suggestions with real previous-word context (the host test only checks they do not crash).
- SandHook/AppCloner remain 32-bit only.
