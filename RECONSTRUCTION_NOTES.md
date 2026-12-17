# APK reverse-engineering notes — Prince Anas Keyboard

## Goal and application identity

Rebuild the old keyboard as **كيبورد البرنس أنس / Prince Anas Keyboard** in a clean Android project.

The owner confirmed that the legacy signing key and its passwords are unavailable. The new app therefore uses:
- New application ID: `com.anasgdxj.princekeyboard`
- A newly generated signing key at release time
- A separate installation; it will not replace/update the old app

The old application ID `com.prince_fahd08np` is only a fact about the archived APK. It must not be used as the new app ID.

## Input reviewed

- Original APK: `كيبورد_البرنس_فهودي_V8_بخط_الايفون.apk`
- Original extraction bundle in GitHub Release `v0.1.0`
- DEX files: `classes.dex` and `classes2.dex`
- APK contains an Android IME and bundled legacy Java dependencies; it is not a ready-to-build Android Studio project.

## Verified IME architecture

The JADX decompilation emitted `com.android.inputmethod.latin.DictionaryEditor`, whose declaration is:

- Extends `android.inputmethodservice.InputMethodService`
- Implements `LatinKeyboardBaseView.OnKeyboardActionListener`
- Implements voice input UI listener and shared-preference listener

The source tree contains related classes including `LatinKeyboard`, `LatinKeyboardView`, `LatinKeyboardBaseView`, `CandidateView`, `Suggest`, `WordComposer`, correction/dictionary classes, and voice-input components.

The old manifest summary identified the IME service class as `com.android.inputmethod.latin.DictionaryEditor`, permission `android.permission.BIND_INPUT_METHOD`, intent action `android.view.InputMethod`, and metadata `android.view.im`. The new manifest must re-register the reconstructed IME correctly; its Android application ID is separate from Java class package names.

## Confirmed legacy features in decompiled source

The core IME has code paths and preferences for:
- Keyboard key rendering, press/release, text commits and deletion.
- Arabic/English language configuration and selected input languages.
- Word suggestions, autocorrection, bigram suggestions and user dictionary.
- Voice input integration.
- Gesture actions and cursor control.
- Portrait and landscape layouts.
- Sound, sound volume and vibration.
- Key popups, keyboard height/layout preferences and customization.
- Keyboard/suggestion colors, custom backgrounds and skins/themes.
- Punctuation, smileys, domain shortcuts and other keyboard helpers.

This inventory is derived from JADX output. It does not mean each feature has been ported or verified in the new project.

## Branding and social links requested

- Instagram: https://www.instagram.com/anasgdxj?evlk=MWoyMjNkZGc2Z201Yg==
- YouTube: https://youtube.com/@anasgdxj?si=BpWQSK-dfOrUpnTQ
- Telegram: https://t.me/Lightforever0

Three existing About-screen handlers were identified; reuse those three existing UI slots rather than duplicating them. Other old link locations are listed in `legacy_reference/SOCIAL_AND_BRAND_AUDIT.md`. Do not change Facebook or website destinations without new replacement URLs. Do not rewrite legal attribution wording without confirmation.

## JADX / APKTool status

- GitHub Actions run 7 (`50078629773`) completed and produced 1,687 JADX Java files.
- JADX exited with code 3 and reported 19 decompilation errors. Its output is usable for reverse-engineering but is not a clean build source.
- APKTool 2.12.1 could not open the reconstructed ZIP because the APK's ZIP central directory had legacy filenames without a UTF-8 flag; Java failed with `invalid CEN header (bad entry name or comment)`.
- A local Python normalization test rewrote all 2,083 entries, preserved decoded path names and file contents, removed obsolete ZIP extra fields, set UTF-8 flags where needed, passed CRC verification, and was successfully opened by Java `ZipFile`.
- Reproducible normalizer: `modern_app/tools/normalize_apk_zip.py`.
- GitHub Actions run 8 (`50079433479`) is testing the normalization step and APKTool resource/manifest decoding. Its final result must be checked before claiming the resources have decoded.

## Next build milestones

1. Confirm APKTool manifest/resources decoding succeeds using the normalized archive.
2. Inspect the decoded manifest, resource IDs, layouts, drawables, XML keyboard layouts and preferences.
3. Decide the reconstruction boundary for the legacy DEX: use repaired/ported Java where practical, and rebuild platform-facing components cleanly where necessary.
4. Create the real Android Gradle project under `modern_app/`, not just documentation.
5. Implement IME service and tested key-entry flow before polishing secondary screens.
6. Recreate settings/themes and the three social destinations.
7. Build a debug APK and run device tests; only then prepare a signed release APK using a new private keystore that is never committed.

## No false completion claims

As of these notes, no complete new Android source project or release APK has been produced. The next verifiable result is a successful resource/manifest decode, followed by actual implementation and testing.

## Verified native compatibility recovery — 2026-12-17

Build 53 succeeded after the build pipeline was changed to rebuild the keyboard JNI library rather than repackage the old 32-bit-only binaries.

- Pinned native source: `phuang/LatinIME`, commit `ea575f0e110d829f479805b8aa4b117dc4e349e2`.
- Adapted pointer return/lookup/release to a synchronized opaque-handle registry, preserving the Smali JNI `int` handles while avoiding 64-bit pointer truncation.
- Adapted the native `ProximityInfo` registration class path to the application's existing `com.android.inputmethod.latin.ProximityInfo`.
- Built `libjni_latinime_pt2_new.so` for ARMv7, ARM64, x86 and x86_64.
- Verified each library's LOAD segments are aligned to 16 KB.
- Removed 26 AppCloner metadata/component registrations; the keyboard service remains present.
- Build 53 generated a signed APK with package `com.anasgdxj.princekeyboard`, minSdk 24 and targetSdk 36.
- ZIP integrity passed, APK Signature Scheme v2/v3 passed, and the release certificate SHA-256 is `0453ac30154e74c66bcdcf6afa2ec255722091f5e7dc5028560f5e0841911877`.
- Final APK SHA-256: `6769a07149630eaeb15ae563aa6fd1d6415b7ed6c6b0d16c2b4d68c43d82cb31`.

Build report: https://github.com/anasgdxj/Prince-Anas-Keyboard/actions/runs/50131534683

The build is not represented as fully accepted on a physical handset: no Android device was connected to CI. A physical install, IME enable/select, Arabic and English typing, suggestion lookup, and feature regression test remain the final acceptance checks. The AndroidX Maven migration has not been completed; preserving the legacy runtime was kept as the safer boundary for this reconstruction stage.
