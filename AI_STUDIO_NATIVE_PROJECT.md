# Native Android project status

## Project identity
- Product: Prince Anas Keyboard / كيبورد البرنس أنس
- Application ID and namespace: `com.anasgdxj.princekeyboard`
- Root project: Gradle Kotlin DSL
- Android UI: Kotlin + Jetpack Compose + Material 3
- Current configured version: `versionCode 2`, `versionName 1.1.0`
- Default branch: `feat/official-update-center`

## Current source layout
- `app/src/main/java/com/anasgdxj/princekeyboard/MainActivity.kt`: app entry point.
- `app/src/main/java/com/anasgdxj/princekeyboard/ui/screens/`: setup, home, settings, themes, languages, shortcuts, update centre and about screens.
- `app/src/main/java/com/anasgdxj/princekeyboard/ui/components/`: shared Compose components and keyboard surface/workbench.
- `app/src/main/java/com/anasgdxj/princekeyboard/ime/PrinceAnasInputMethodService.kt`: real system-wide Android input method service.
- `app/src/main/res/xml/method.xml`: Arabic and English IME subtypes.
- `app/src/main/java/com/anasgdxj/princekeyboard/data/`: persistent settings, auto-text repository, models and shortcut file codec.
- `app/src/main/java/com/anasgdxj/princekeyboard/engine/BinaryDictionary.kt`: native dictionary bridge and Kotlin fallback reader.
- `app/src/main/java/com/android/inputmethod/latin/`: Java declarations that must match the C++ JNI registrations.
- `app/src/main/cpp/latinime_legacy/`: CMake project, JNI bridge and upstream LatinIME native dictionary engine.
- `app/src/main/assets/dictionaries/`: two original English binary dictionaries.

## What has been carried into this native project
The 31 native C/C++ source/header files in the prior `modern_app/native/latinime_legacy/` source tree were checked against this branch. All 31 have identical Git blob hashes at their migrated `app/src/main/cpp/latinime_legacy/` paths. The original CMake project and JNI bridges are present.
The two original dictionary asset names are present in the Android assets directory. The Android Java JNI bridge declares the native methods for dictionary access and proximity information.
The Compose app contains screens for setup, home, settings, themes, languages, shortcuts, updates and about. The keyboard service uses `InputConnection` to send key output to the host app.

## Current behavior represented in source
- Arabic and English keyboard layouts.
- Shift, symbols, language switching, long-press alternates, deletion, space and editor-action/enter handling.
- Candidate row and English dictionary suggestions/correction.
- Auto-text shortcut expansion and CRUD/import/export paths.
- Persistent keyboard settings, key height, number-row preference, sound and vibration settings.
- Six local theme identifiers are defined in the current data model.
- Release/update centre UI and Telegram shortcuts hub.

## Important boundaries — not full legacy parity
- The bundled original binary dictionaries are English dictionaries. This does not establish Arabic predictive dictionary coverage.
- The C++/JNI source is in the Android project and CMake is configured for `arm64-v8a` and `armeabi-v7a`; packaging and runtime JNI loading still need CI/device evidence. A native source file or object file alone is not proof of a packaged, working engine.
- If the native library cannot load, `BinaryDictionaryEngine` has a Kotlin reader fallback. The app/test status must identify which engine mode is active.
- The six in-app theme presets do not constitute the entire original legacy theme catalogue or prove remote theme download/install support.
- Original Java UI reference classes and the legacy feature map are preserved under `legacy_reference/`; they are not compiled into the app. Port missing behavior into Kotlin/Compose.
- Swipe typing, full composing/selection/cursor behavior, broad legacy settings parity, remote themes and complete historical dialogs/actions still require explicit verification.
- Robolectric/unit/CI tests are not a substitute for testing the IME in real external apps on a physical Android device.

## Build environment
- Gradle wrapper: see `gradle/wrapper/gradle-wrapper.properties`.
- Current configured Android Gradle Plugin / Kotlin versions: `gradle/libs.versions.toml`.
- JDK target: 21.
- compileSdk: 36.
- NDK: 26.3.11579264.
- CMake: 3.22.1.
- Supported configured ABIs: `arm64-v8a`, `armeabi-v7a`.

Run:
```bash
./gradlew --no-daemon clean testDebugUnitTest assembleDebug
```

## Signing
The Debug build uses a development signing configuration. Release is intentionally unsigned. The owner's original signing key is not stored in Git. Never create a new key or publish a Release until the original signing identity and certificate continuity have been checked through secure secrets.

## CI
`.github/workflows/android-native-validation.yml` builds the debug APK, runs unit tests and checks package identity, IME service build inclusion, both configured native ABIs and the original dictionary assets. It does not use an emulator or certify physical-device behavior.
