# Engineering instructions for Prince Anas Keyboard

## Product and source of truth
- This repository's deliverable is a native Android application.
- Work in the root Gradle project and the `app/` module.
- Use Kotlin, Jetpack Compose, Android framework APIs, and the existing C++/JNI LatinIME engine.
- Never replace the Android project with React, Vite, HTML, a PWA, or a WebView.
- Keep the application identity exactly `com.anasgdxj.princekeyboard` and the visible name `كيبورد البرنس أنس` / Prince Anas Keyboard.

## Keyboard contract
- Keep `app/src/main/java/com/anasgdxj/princekeyboard/ime/PrinceAnasInputMethodService.kt` registered in the manifest as an exported InputMethodService protected by `android.permission.BIND_INPUT_METHOD`.
- Preserve `android.view.InputMethod` and `@xml/method` metadata.
- All key output to other apps must go through the active `InputConnection`.
- Keep Arabic and English layouts, delete/enter/space/shift/symbols, candidate selection, long-press alternates, preferences, and shortcut expansion working.
- Never claim the IME has been tested on a physical phone unless it actually has.

## Native dictionary contract
- The native C++ engine is under `app/src/main/cpp/latinime_legacy/`.
- JNI bridge declarations live in `app/src/main/java/com/android/inputmethod/latin/`.
- Preserve the JNI class names, method names, signatures, and opaque-handle implementation together. A change to one side requires matching changes to the other.
- The two bundled binary dictionaries are:
  - `app/src/main/assets/dictionaries/raw_en_binary.dict`
  - `app/src/main/assets/dictionaries/raw-en_en_binary.dict`
- The currently bundled original dictionaries are English. Do not invent an Arabic dictionary or label English-only prediction as Arabic prediction.
- `BinaryDictionaryEngine` reports whether it is using LatinIME JNI or its Kotlin reader fallback. Preserve honest runtime reporting.

## Build and release safety
- CI: `.github/workflows/android-native-validation.yml`.
- Use the Gradle wrapper; do not commit `.gradle/`, `build/`, `.cxx/`, object files, or generated APKs.
- Debug signing is for development only.
- Release is intentionally unsigned until the owner's existing release keystore is supplied through secure GitHub secrets. Never create a replacement key, print secrets, commit a keystore, or sign Release with Debug.
- Do not publish a release or change versionCode/versionName without an explicit compatibility review.

## Legacy references
- `legacy_reference/` holds non-compiled reference source and feature maps from the reconstructed legacy app.
- These files are references for porting behavior, not source sets and not a reason to introduce duplicate Java activities into the application.
- Port behavior into the current Kotlin/Compose architecture deliberately, keeping the native keyboard service separate from the settings UI.

## Completion standard
For each feature, distinguish implemented, unit-tested, CI-verified, and physical-device-verified states. Do not state full legacy parity until every required feature has evidence and real-device tests have been completed.
