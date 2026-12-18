# Native keyboard engine: ARM64 compatibility status

## Verified state from the legacy rebuild

The reconstructed APK preserves the original native LatinIME engine file,
`libjni_latinime_pt2_new.so`, but that library is present only for the legacy
32-bit ABIs found in the original package: `armeabi`, `armeabi-v7a`,
`x86`, and `mips`. There is no `arm64-v8a` build of this engine.

The Java JNI declarations in the decoded app also pass native object handles
through Java `int` values: the dictionary open method returns `int`, close
accepts `int`, and the proximity-info object uses an `int` handle. Those are
32-bit pointer-style handles in the legacy implementation. Compiling or
inserting a 64-bit shared library without changing that contract would risk
truncating native pointers.

## Required work before a release APK

1. Recover or reconstruct the matching C/C++ source for the exact
   `pt2_new` dictionary/proximity implementation. The APK contains binaries,
   not the NDK source or build files.
2. Port native handles to 64-bit-safe JNI signatures (or implement and test a
   handle table). Update the corresponding Smali declarations consistently.
3. Build `libjni_latinime_pt2_new.so` for `arm64-v8a` from that matching source.
   Do not substitute an unrelated LatinIME library or rename another .so.
4. Verify dictionary open/close, word validity, suggestions, bigrams, touch
   proximity, and keyboard language/layout switching on a 64-bit device.
5. Keep the release blocked until both the ARM64 ELF and JNI handle contract
   pass the repository's static audit and the native engine passes device tests.

## CI protection

`modern_app/tools/audit_native_abi.py` audits the built APK and the decoded
Smali signatures. The rebuild workflow runs it before signing. If ARM64 support
or the 64-bit JNI handle contract is missing, CI fails closed and does not
publish a signed release APK. Unsigned output is retained only for diagnostics.

This note is an engineering status record, not a claim that the ARM64 port has
already been implemented or runtime-tested.
