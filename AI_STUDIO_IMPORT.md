# Google AI Studio import — native Android project

## Project status

The repository now contains a conventional root-level Android Gradle project:
- `settings.gradle.kts`, root `build.gradle.kts`, and `gradle.properties`
- `app/build.gradle.kts`
- `app/src/main/AndroidManifest.xml`
- Kotlin source under `app/src/main/java`
- Jetpack Compose UI and an actual Android `InputMethodService`
- Input-method metadata under `app/src/main/res/xml/method.xml`

This is a **first native source migration slice**, not a complete source-level port of every legacy feature. It implements the Arabic/English keyboard path, setup screen, both verified original English dictionary assets, the original C++ LatinIME JNI engine, live English keystroke correction candidates and an English next-word candidate strip. Host tests pass on the original dictionaries; bigram data is sparse, and live behavior has not yet been tested on a physical phone. Arabic prediction, user dictionary, theme catalogue, complete settings, autotext database/editor, auxiliary activities and remote services still need migration. Do not claim full feature parity.

The legacy APK pipeline remains under `.github/workflows/decompile-legacy-apk.yml`. It is intentionally preserved as the production reference while source parity is developed.

## Import into Google AI Studio

1. Open Google AI Studio Build.
2. Select **Android** as the platform (not Web).
3. Use **Add files (+) → Import from GitHub**.
4. Select `anasgdxj/Prince-Anas-Keyboard` and branch `feat/official-update-center`.
5. Verify that Code view opens the root `settings.gradle.kts` and the `app/` Android module.
6. Keep the project in Android mode. Reject React, Vite, HTML, PWA or WebView substitutions.

## Native app contract

- App: Prince Anas Keyboard / كيبورد البرنس أنس
- Application ID: `com.anasgdxj.princekeyboard`
- Language/UI: Kotlin + Jetpack Compose
- IME: `com.anasgdxj.princekeyboard.ime.PrinceKeyboardService`
- Input-method permission: `android.permission.BIND_INPUT_METHOD`
- Official updates: https://t.me/PrinceAnasApp_Official

## Source migration rules

1. Continue porting actual behavior from `modern_app/UI_FUNCTION_MAP.md` and `GEMINI.md`; do not make screens that only look functional.
2. Preserve the keyboard service lifecycle, `InputConnection` operations, Arabic/English key mapping, dictionaries, suggestions, user dictionary and language switching.
3. Port settings and theme persistence with compatible data migrations.
4. Keep the existing autotext database schema and connect shortcut editing to the actual suggestion/input engine.
5. Rebuild the original native dictionary/JNI functionality or replace it only after equivalent behavior and ABI tests.
6. Preserve the existing APK reconstruction pipeline until the new source project has passed feature parity, signature and physical-device tests.
7. Never commit keystores, signing passwords, API tokens or user data.

## Build and validation

Run `gradle assembleDebug` with JDK 17 and Android SDK 36. The CI workflow `.github/workflows/native-android-source.yml` builds the project and validates the IME manifest without launching an emulator.

The debug APK is for source validation only. Do not use it to overwrite an installed release because debug signing is not the release signing identity. Do not publish an update until the release key and package compatibility are verified.
